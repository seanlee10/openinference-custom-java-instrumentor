package com.example.openinference.autoconfigure;

import com.example.openinference.core.OpenInferenceAttributes;
import com.example.openinference.core.Spans;
import com.example.openinference.core.Traced;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Implements {@link Traced}: wraps annotated Spring bean methods in an
 * OpenInference span. Captures args as input.value, return value as
 * output.value, marks ERROR + records the exception on failure.
 */
@Aspect
public class TracedAspect {

    private final Tracer tracer;
    private final ObjectMapper mapper = new ObjectMapper();

    public TracedAspect(OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer("openinference-tracing-aop", "0.1.0");
    }

    @Around("@annotation(traced)")
    public Object trace(ProceedingJoinPoint pjp, Traced traced) throws Throwable {
        MethodSignature sig = (MethodSignature) pjp.getSignature();
        String spanName = traced.name().isEmpty()
                ? sig.getDeclaringType().getSimpleName() + "." + sig.getName()
                : traced.name();

        Span span = tracer.spanBuilder(spanName)
                .setSpanKind(SpanKind.INTERNAL)
                .startSpan();
        span.setAttribute(OpenInferenceAttributes.SPAN_KIND, traced.kind().name());

        try (Scope ignored = span.makeCurrent()) {
            Spans.resetMessageIndices();

            if (traced.captureArgs()) {
                span.setAttribute(OpenInferenceAttributes.INPUT_VALUE, serializeArgs(sig, pjp.getArgs()));
                span.setAttribute(OpenInferenceAttributes.INPUT_MIME_TYPE, "application/json");
            }

            Object result = pjp.proceed();

            if (traced.captureResult() && result != null) {
                span.setAttribute(OpenInferenceAttributes.OUTPUT_VALUE, serialize(result));
                span.setAttribute(OpenInferenceAttributes.OUTPUT_MIME_TYPE, "application/json");
            }

            span.setStatus(StatusCode.OK);
            return result;

        } catch (Throwable t) {
            span.recordException(t);
            span.setStatus(StatusCode.ERROR,
                    t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
            throw t;
        } finally {
            span.end();
        }
    }

    private String serializeArgs(MethodSignature sig, Object[] args) {
        Map<String, Object> named = new LinkedHashMap<>();
        String[] names = sig.getParameterNames();
        for (int i = 0; i < args.length; i++) {
            String key = (names != null && i < names.length) ? names[i] : "arg" + i;
            named.put(key, args[i]);
        }
        return serialize(named);
    }

    private String serialize(Object value) {
        try {
            return value instanceof String s ? s : mapper.writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }
}
