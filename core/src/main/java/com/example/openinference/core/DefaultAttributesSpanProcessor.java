package com.example.openinference.core;

import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.context.Context;
import io.opentelemetry.sdk.trace.ReadWriteSpan;
import io.opentelemetry.sdk.trace.ReadableSpan;
import io.opentelemetry.sdk.trace.SpanProcessor;

/**
 * Injects attributes into every span at start time, from two sources:
 *
 * 1. Static defaults — fixed values configured once (application.yml or
 *    builder), e.g. metadata.environment, metadata.team.
 * 2. {@link TraceContext} — per-request/thread values set once at the edge
 *    (session.id, user.id, customer tier, ...).
 *
 * Registered automatically by {@link ArizeTracing}; you never call this
 * directly. Span-level attributes set later (via Spans.* or @Traced) win
 * over these on key collision, since later writes overwrite.
 */
public final class DefaultAttributesSpanProcessor implements SpanProcessor {

    private final Attributes staticDefaults;

    public DefaultAttributesSpanProcessor(Attributes staticDefaults) {
        this.staticDefaults = staticDefaults == null ? Attributes.empty() : staticDefaults;
    }

    @Override
    public void onStart(Context parentContext, ReadWriteSpan span) {
        span.setAllAttributes(staticDefaults);
        TraceContext.snapshot().forEach(span::setAttribute);
    }

    @Override
    public boolean isStartRequired() { return true; }

    @Override
    public void onEnd(ReadableSpan span) { /* no-op */ }

    @Override
    public boolean isEndRequired() { return false; }
}
