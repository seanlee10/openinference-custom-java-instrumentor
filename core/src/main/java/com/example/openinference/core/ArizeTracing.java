package com.example.openinference.core;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.otlp.trace.OtlpGrpcSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Programmatic bootstrap for plain (non-Spring) Java apps — the Java
 * equivalent of Python's {@code arize.otel.register()}.
 *
 * <pre>{@code
 * ArizeTracing tracing = ArizeTracing.builder()
 *         .spaceId(System.getenv("ARIZE_SPACE_ID"))
 *         .apiKey(System.getenv("ARIZE_API_KEY"))
 *         .projectName("my-app")
 *         .build();
 * LlmTracer llmTracer = tracing.llmTracer();
 * // ... at shutdown:
 * tracing.shutdown();
 * }</pre>
 */
public final class ArizeTracing {

    public static final String DEFAULT_ENDPOINT = "https://otlp.arize.com/v1";

    private final OpenTelemetry openTelemetry;
    private final SdkTracerProvider tracerProvider;

    private ArizeTracing(OpenTelemetry otel, SdkTracerProvider provider) {
        this.openTelemetry = otel;
        this.tracerProvider = provider;
    }

    public OpenTelemetry openTelemetry() { return openTelemetry; }

    public LlmTracer llmTracer() { return new LlmTracer(openTelemetry); }

    /** Flush buffered spans and release resources. Call once at app shutdown. */
    public void shutdown() {
        tracerProvider.shutdown().join(10, TimeUnit.SECONDS);
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String spaceId;
        private String apiKey;
        private String projectName;
        private String modelVersion = "v1";
        private String endpoint = DEFAULT_ENDPOINT;
        private final java.util.Map<String, String> defaultAttributes = new java.util.LinkedHashMap<>();

        public Builder spaceId(String v)      { this.spaceId = v; return this; }
        public Builder apiKey(String v)       { this.apiKey = v; return this; }
        public Builder projectName(String v)  { this.projectName = v; return this; }
        public Builder modelVersion(String v) { this.modelVersion = v; return this; }
        public Builder endpoint(String v)     { this.endpoint = v; return this; }

        /** Static attribute stamped onto every span (e.g. metadata.environment=prod). */
        public Builder defaultAttribute(String key, String value) {
            this.defaultAttributes.put(key, value);
            return this;
        }

        public Builder defaultAttributes(java.util.Map<String, String> attrs) {
            if (attrs != null) this.defaultAttributes.putAll(attrs);
            return this;
        }

        public ArizeTracing build() {
            require(spaceId, "spaceId");
            require(apiKey, "apiKey");
            require(projectName, "projectName");

            Resource resource = Resource.getDefault().merge(Resource.create(
                    Attributes.builder()
                            .put("model_id", projectName)
                            .put("model_version", modelVersion)
                            .put("openinference.project.name", projectName)
                            .build()));

            OtlpGrpcSpanExporter exporter = OtlpGrpcSpanExporter.builder()
                    .setEndpoint(endpoint)
                    .addHeader("space_id", spaceId)
                    .addHeader("api_key", apiKey)
                    .setTimeout(Duration.ofSeconds(20))
                    .build();

            var defaultsBuilder = Attributes.builder();
            defaultAttributes.forEach(defaultsBuilder::put);

            SdkTracerProvider provider = SdkTracerProvider.builder()
                    .setResource(resource)
                    .addSpanProcessor(new DefaultAttributesSpanProcessor(defaultsBuilder.build()))
                    .addSpanProcessor(BatchSpanProcessor.builder(exporter)
                            .setScheduleDelay(Duration.ofSeconds(5))
                            .build())
                    .build();

            OpenTelemetrySdk sdk = OpenTelemetrySdk.builder()
                    .setTracerProvider(provider)
                    .build();

            return new ArizeTracing(sdk, provider);
        }

        private static void require(String v, String name) {
            if (v == null || v.isBlank()) {
                throw new IllegalStateException("ArizeTracing: '" + name + "' is required");
            }
        }
    }
}
