package com.example.openinference.core;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thread-scoped attribute context. Values put here are automatically copied
 * onto every span started on this thread (by {@link DefaultAttributesSpanProcessor}),
 * so you set them once per request instead of in every @Traced method:
 *
 * <pre>{@code
 * // e.g. in an auth filter / interceptor, once per request:
 * TraceContext.sessionId(httpSession.getId());
 * TraceContext.userId(principal.getName());
 * TraceContext.put("metadata.customer_tier", tier);
 *
 * // ... every span created while handling this request now carries these.
 * }</pre>
 *
 * The Spring starter registers a servlet filter that calls {@link #clear()}
 * after each request, so values never leak across requests on pooled threads.
 * In non-servlet apps, call clear() yourself when the unit of work ends.
 *
 * Note: ThreadLocal-based, so values don't follow work handed off to other
 * threads (@Async, CompletableFuture on another executor). Re-set them on the
 * worker thread if you trace across async boundaries.
 */
public final class TraceContext {

    private static final ThreadLocal<Map<String, String>> CTX =
            ThreadLocal.withInitial(LinkedHashMap::new);

    private TraceContext() {}

    public static void put(String key, String value) {
        if (key != null && value != null) {
            CTX.get().put(key, value);
        }
    }

    /** OpenInference standard key — groups spans into sessions in Arize. */
    public static void sessionId(String value) { put("session.id", value); }

    /** OpenInference standard key — user attribution in Arize. */
    public static void userId(String value) { put("user.id", value); }

    public static Map<String, String> snapshot() {
        return Map.copyOf(CTX.get());
    }

    public static void clear() {
        CTX.remove();
    }
}
