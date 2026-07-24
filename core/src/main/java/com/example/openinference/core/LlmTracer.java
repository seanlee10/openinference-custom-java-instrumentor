package com.example.openinference.core;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.Tracer;

import java.util.function.Function;

/**
 * Entry point for creating OpenInference spans. One instance per app,
 * built from any OpenTelemetry instance (the Spring starter provides
 * it as a bean; plain apps use {@link ArizeTracing#initialize}).
 */
public final class LlmTracer {

    private final Tracer tracer;

    public LlmTracer(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("openinference-tracing", "0.1.0");
    }

    /** Start an LLM span. Use with try-with-resources; call {@code span.error(e)} in your catch block. */
    public LlmSpan llmSpan(String name) {
        return span(name, OpenInferenceAttributes.Kind.LLM);
    }

    /** Start a span of any OpenInference kind (CHAIN, AGENT, TOOL, RETRIEVER, ...). */
    public LlmSpan span(String name, OpenInferenceAttributes.Kind kind) {
        return new LlmSpan(
                tracer.spanBuilder(name).setSpanKind(SpanKind.INTERNAL).startSpan(),
                kind);
    }

    /**
     * Functional variant with automatic error handling: exceptions are
     * recorded on the span, the span is marked ERROR, and rethrown.
     *
     * <pre>{@code
     * String answer = llmTracer.traceLlm("ChatCompletion", span -> {
     *     span.modelName("gpt-4o-mini").inputMessage("user", msg);
     *     String out = callModel(msg);
     *     span.outputMessage("assistant", out);
     *     return out;
     * });
     * }</pre>
     */
    public <T> T traceLlm(String name, Function<LlmSpan, T> work) {
        return trace(name, OpenInferenceAttributes.Kind.LLM, work);
    }

    public <T> T trace(String name, OpenInferenceAttributes.Kind kind, Function<LlmSpan, T> work) {
        try (LlmSpan span = span(name, kind)) {
            try {
                return work.apply(span);
            } catch (RuntimeException e) {
                span.error(e);
                throw e;
            }
        }
    }
}
