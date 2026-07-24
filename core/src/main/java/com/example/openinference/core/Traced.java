package com.example.openinference.core;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method to be wrapped in an OpenInference span. Requires the
 * Spring Boot starter (AOP-based) — annotate any Spring bean method:
 *
 * <pre>{@code
 * @Traced(kind = Kind.LLM, name = "ChatCompletion")
 * public String chat(String userMessage) { ... }
 *
 * @Traced(kind = Kind.RETRIEVER)
 * public List<Doc> search(String query) { ... }
 * }</pre>
 *
 * The aspect automatically records: span kind, method arguments as
 * {@code input.value}, return value as {@code output.value}, latency,
 * and exceptions (span marked ERROR).
 *
 * For LLM-specific attributes the aspect can't infer (messages, token
 * counts, model name), enrich the active span from inside the method
 * via the static {@link Spans} helper.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Traced {

    /** OpenInference span kind. */
    OpenInferenceAttributes.Kind kind() default OpenInferenceAttributes.Kind.CHAIN;

    /** Span name; defaults to ClassName.methodName. */
    String name() default "";

    /** Serialize method arguments into input.value (default true). Disable for sensitive args. */
    boolean captureArgs() default true;

    /** Serialize return value into output.value (default true). */
    boolean captureResult() default true;
}
