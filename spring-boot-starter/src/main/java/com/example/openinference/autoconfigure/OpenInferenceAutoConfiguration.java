package com.example.openinference.autoconfigure;

import com.example.openinference.core.ArizeTracing;
import com.example.openinference.core.LlmTracer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configures Arize AX tracing. Activates when the starter is on the
 * classpath and {@code arize.enabled} is true (the default). Consumer apps
 * only need the dependency plus arize.* properties, then inject
 * {@link LlmTracer} anywhere.
 *
 * The {@link ArizeTracing} bean's destroyMethod flushes buffered spans on
 * application shutdown.
 */
@AutoConfiguration
@EnableConfigurationProperties(ArizeProperties.class)
@ConditionalOnProperty(prefix = "arize", name = "enabled", havingValue = "true", matchIfMissing = true)
public class OpenInferenceAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean
    public ArizeTracing arizeTracing(ArizeProperties props) {
        return ArizeTracing.builder()
                .spaceId(props.getSpaceId())
                .apiKey(props.getApiKey())
                .projectName(props.getProjectName())
                .modelVersion(props.getModelVersion())
                .endpoint(props.getEndpoint())
                .defaultAttributes(props.getDefaultAttributes())
                .build();
    }

    /** Clears per-request TraceContext values after each HTTP request (servlet apps only). */
    @Bean
    @ConditionalOnClass(name = "org.springframework.web.filter.OncePerRequestFilter")
    @ConditionalOnMissingBean
    public TraceContextCleanupFilter traceContextCleanupFilter() {
        return new TraceContextCleanupFilter();
    }

    @Bean
    @ConditionalOnMissingBean
    public LlmTracer llmTracer(ArizeTracing tracing) {
        return tracing.llmTracer();
    }

    /** Enables the @Traced annotation. Active when Spring AOP is on the classpath (it ships with the starter). */
    @Bean
    @ConditionalOnClass(name = "org.aspectj.lang.ProceedingJoinPoint")
    @ConditionalOnMissingBean
    public TracedAspect tracedAspect(ArizeTracing tracing) {
        return new TracedAspect(tracing.openTelemetry());
    }
}
