package com.example.openinference.core;

import io.opentelemetry.api.trace.Span;

import java.util.concurrent.atomic.AtomicInteger;

import static com.example.openinference.core.OpenInferenceAttributes.*;

/**
 * Enrich the currently active span from anywhere — typically from inside a
 * {@code @Traced} method, where the aspect owns the span lifecycle but can't
 * know LLM-specific details:
 *
 * <pre>{@code
 * @Traced(kind = Kind.LLM, name = "ChatCompletion")
 * public String chat(String userMessage) {
 *     Spans.model("gpt-4o-mini", "openai");
 *     Spans.inputMessage("user", userMessage);
 *
 *     String responseJson = postToModel(userMessage);
 *     String content = extract(responseJson);
 *
 *     Spans.outputMessage("assistant", content);
 *     Spans.tokenCounts(promptTokens, completionTokens);
 *     return content;
 * }
 * }</pre>
 *
 * All methods are no-ops if there's no active span, so code stays safe
 * when tracing is disabled (arize.enabled=false).
 *
 * Message indices are tracked per-thread and reset by the aspect at span
 * start, so sequential inputMessage() calls flatten correctly to
 * llm.input_messages.0, .1, ...
 */
public final class Spans {

    private Spans() {}

    private static final ThreadLocal<AtomicInteger> INPUT_IDX =
            ThreadLocal.withInitial(() -> new AtomicInteger(0));
    private static final ThreadLocal<AtomicInteger> OUTPUT_IDX =
            ThreadLocal.withInitial(() -> new AtomicInteger(0));

    /** Called by the aspect (or LlmSpan) when a new span becomes current. */
    public static void resetMessageIndices() {
        INPUT_IDX.get().set(0);
        OUTPUT_IDX.get().set(0);
    }

    public static void model(String modelName, String provider) {
        Span span = Span.current();
        span.setAttribute(LLM_MODEL_NAME, modelName);
        span.setAttribute(LLM_PROVIDER, provider);
        span.setAttribute(LLM_SYSTEM, provider);
    }

    public static void invocationParameters(String json) {
        Span.current().setAttribute(LLM_INVOCATION_PARAMETERS, json);
    }

    public static void inputMessage(String role, String content) {
        int i = INPUT_IDX.get().getAndIncrement();
        Span span = Span.current();
        span.setAttribute(inputMessageRole(i), role);
        span.setAttribute(inputMessageContent(i), content);
    }

    public static void outputMessage(String role, String content) {
        int i = OUTPUT_IDX.get().getAndIncrement();
        Span span = Span.current();
        span.setAttribute(outputMessageRole(i), role);
        span.setAttribute(outputMessageContent(i), content);
    }

    public static void tokenCounts(long prompt, long completion) {
        Span span = Span.current();
        span.setAttribute(TOKEN_COUNT_PROMPT, prompt);
        span.setAttribute(TOKEN_COUNT_COMPLETION, completion);
        span.setAttribute(TOKEN_COUNT_TOTAL, prompt + completion);
    }

    public static void attribute(String key, String value) {
        Span.current().setAttribute(key, value);
    }
}
