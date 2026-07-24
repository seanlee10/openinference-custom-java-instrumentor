package com.example.openinference.core;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.context.Scope;

import static com.example.openinference.core.OpenInferenceAttributes.*;

/**
 * Fluent, AutoCloseable wrapper around an OpenTelemetry span carrying
 * OpenInference LLM conventions. Designed for try-with-resources:
 *
 * <pre>{@code
 * try (LlmSpan span = llmTracer.llmSpan("ChatCompletion")) {
 *     span.modelName("gpt-4o-mini")
 *         .provider("openai")
 *         .invocationParameters("{\"temperature\":0.2}")
 *         .inputMessage("system", systemPrompt)
 *         .inputMessage("user", userMessage);
 *
 *     String response = callModel(...);   // your POST request
 *
 *     span.outputMessage("assistant", content)
 *         .tokenCounts(promptTokens, completionTokens);
 * } // span ends + exports automatically; uncaught exceptions mark it ERROR
 * }</pre>
 *
 * The span is {@code makeCurrent()} on creation, so any child spans
 * (tool calls, retrievals) started inside the block nest under it.
 */
public final class LlmSpan implements AutoCloseable {

    private final Span span;
    private final Scope scope;
    private int inputIdx = 0;
    private int outputIdx = 0;
    private boolean errored = false;

    LlmSpan(Span span, OpenInferenceAttributes.Kind kind) {
        this.span = span;
        this.span.setAttribute(SPAN_KIND, kind.name());
        this.scope = span.makeCurrent();
    }

    public LlmSpan modelName(String model) {
        span.setAttribute(LLM_MODEL_NAME, model);
        return this;
    }

    public LlmSpan provider(String provider) {
        span.setAttribute(LLM_PROVIDER, provider);
        span.setAttribute(LLM_SYSTEM, provider);
        return this;
    }

    /** JSON string of model parameters, e.g. {"temperature":0.2,"max_tokens":1024}. */
    public LlmSpan invocationParameters(String json) {
        span.setAttribute(LLM_INVOCATION_PARAMETERS, json);
        return this;
    }

    /** Appends one message to the structured input transcript. Call in order. */
    public LlmSpan inputMessage(String role, String content) {
        span.setAttribute(inputMessageRole(inputIdx), role);
        span.setAttribute(inputMessageContent(inputIdx), content);
        inputIdx++;
        return this;
    }

    /** Appends one message to the structured output transcript. */
    public LlmSpan outputMessage(String role, String content) {
        span.setAttribute(outputMessageRole(outputIdx), role);
        span.setAttribute(outputMessageContent(outputIdx), content);
        outputIdx++;
        return this;
    }

    /** Raw request payload — shown in the span I/O panel. */
    public LlmSpan input(String value, String mimeType) {
        span.setAttribute(INPUT_VALUE, value);
        span.setAttribute(INPUT_MIME_TYPE, mimeType);
        return this;
    }

    /** Raw response payload — shown in the span I/O panel. */
    public LlmSpan output(String value, String mimeType) {
        span.setAttribute(OUTPUT_VALUE, value);
        span.setAttribute(OUTPUT_MIME_TYPE, mimeType);
        return this;
    }

    public LlmSpan tokenCounts(long prompt, long completion) {
        span.setAttribute(TOKEN_COUNT_PROMPT, prompt);
        span.setAttribute(TOKEN_COUNT_COMPLETION, completion);
        span.setAttribute(TOKEN_COUNT_TOTAL, prompt + completion);
        return this;
    }

    /** Arbitrary extra attribute (e.g. metadata.*, session.id, user.id). */
    public LlmSpan attribute(String key, String value) {
        span.setAttribute(key, value);
        return this;
    }

    /** Record a failure. The span is marked ERROR on close. */
    public LlmSpan error(Throwable t) {
        errored = true;
        span.recordException(t);
        span.setStatus(StatusCode.ERROR, t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        return this;
    }

    /** Access the underlying OTel span for anything not covered here. */
    public Span raw() {
        return span;
    }

    @Override
    public void close() {
        if (!errored) {
            span.setStatus(StatusCode.OK);
        }
        scope.close();
        span.end();
    }
}
