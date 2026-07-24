# openinference-tracing

A reusable Java library for creating **OpenInference LLM spans** and exporting them to **Arize AX** — drop it into any Java app instead of hand-rolling OTel setup and attribute names every time.

Modules:

| Module | What it is |
|---|---|
| `openinference-tracing-core` | Framework-agnostic: attribute constants, fluent `LlmSpan` / `LlmTracer` API, and `ArizeTracing` bootstrap (the Java equivalent of Python's `arize.otel.register()`). |
| `openinference-tracing-spring-boot-starter` | Spring Boot 3 auto-configuration. Add the dependency, set `arize.*` properties, inject `LlmTracer`. |
| `demo-app` | A runnable Spring Boot server that exercises the starter and exports real traces to Arize. Not part of the published library. |

## Build

The project builds with **Gradle** (JDK 17+):

```bash
./gradlew build          # compile all modules + run tests
./gradlew publishToMavenLocal   # if publishing is configured, install to ~/.m2 for local consumers
```

### Run the demo

The demo makes a **real OpenAI Chat Completions call**, so it needs an OpenAI key. Copy `.env.example` to `.env` and set `OPENAI_API_KEY` (`.env` is gitignored and sourced by `run-demo.sh`):

```bash
cp .env.example .env      # then edit OPENAI_API_KEY
./run-demo.sh             # sources .env + Arize creds from the active ax profile, starts on :8080
# then:
curl -s localhost:8080/chat -H 'Content-Type: application/json' -d '{"message":"hi"}'
```

Without a key the app still starts, but `/chat` fails fast (HTTP 500) rather than mocking a reply.

## Usage in a Spring Boot app

**1. Add the starter:**

```xml
<dependency>
    <groupId>com.example.openinference</groupId>
    <artifactId>openinference-tracing-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

**2. Configure `application.yml`:**

```yaml
arize:
  space-id: ${ARIZE_SPACE_ID}
  api-key: ${ARIZE_API_KEY}
  project-name: my-service        # project name in Arize
  # endpoint: https://otlp.eu-west-1a.prod.eu.arize.com/v1   # EU spaces
  # enabled: false                # kill switch for local dev
```

**3. Inject `LlmTracer` and wrap your model call:**

```java
@Service
public class ChatService {

    private final LlmTracer llmTracer;
    // ... your RestClient etc.

    public String chat(String userMessage) {
        try (LlmSpan span = llmTracer.llmSpan("ChatCompletion")) {
            span.modelName("gpt-4o-mini")
                .provider("openai")
                .invocationParameters("{\"temperature\":0.2}")
                .inputMessage("system", "You are a helpful assistant.")
                .inputMessage("user", userMessage);

            String responseJson = postToModel(userMessage);   // your existing POST
            String content = extractContent(responseJson);

            span.output(responseJson, "application/json")
                .outputMessage("assistant", content)
                .tokenCounts(promptTokens(responseJson), completionTokens(responseJson));

            return content;
        } catch (Exception e) {
            // span.error(e) inside the try if you want the exception recorded
            throw e;
        }
    }
}
```

### Default attributes — set once, applied to every span

Three layers, so you never repeat yourself inside methods:

**1. Static app-wide values** — application.yml, stamped on every span:

```yaml
arize:
  default-attributes:
    "[metadata.environment]": prod
    "[metadata.team]": platform
```

**2. Per-request values** — set once at the edge (auth filter/interceptor), and every span in that request carries them automatically via `TraceContext` + a SpanProcessor:

```java
// in your auth filter, once per request:
TraceContext.userId(principal.getName());
TraceContext.sessionId(request.getSession().getId());
TraceContext.put("metadata.customer_tier", tier);
```

The starter auto-registers a cleanup filter so these never leak across requests on pooled threads. (ThreadLocal-based — re-set on worker threads if you go async.)

**3. Per-span values** — `Spans.attribute(...)` inside the method, only for things specific to that one call. On key collision, per-span values win over defaults.

### Annotation style — just decorate your existing method

The starter ships an AOP aspect, so tracing an existing method is one annotation:

```java
@Service
public class ChatService {

    @Traced(kind = Kind.LLM, name = "ChatCompletion")
    public String chat(String userMessage) {
        Spans.model("gpt-4o-mini", "openai");          // optional enrichment
        Spans.inputMessage("user", userMessage);

        String responseJson = postToModel(userMessage); // your existing POST — unchanged
        String content = extractContent(responseJson);

        Spans.outputMessage("assistant", content);
        Spans.tokenCounts(promptTokens(responseJson), completionTokens(responseJson));
        return content;
    }

    @Traced(kind = Kind.RETRIEVER)
    public List<Document> search(String query) { ... }

    @Traced(kind = Kind.TOOL, captureArgs = false)      // skip arg capture for sensitive inputs
    public String lookupCustomer(String customerId) { ... }
}
```

The aspect handles the span lifecycle: kind, method args as `input.value` (JSON), return value as `output.value`, latency, and exception recording with ERROR status. The `Spans.*` static calls are optional enrichment for LLM-specific attributes the aspect can't infer — they're no-ops when there's no active span, so nothing breaks with `arize.enabled=false`.

Nesting works out of the box: an `@Traced(kind = AGENT)` method calling `@Traced(kind = LLM)` and `@Traced(kind = TOOL)` methods produces the full tree in Arize.

**Caveat (standard Spring AOP):** the annotation only fires on calls that cross a bean boundary — a `this.otherMethod()` self-invocation inside the same class bypasses the proxy and creates no span. Split into separate beans or use the fluent API for those cases.

### Fluent style

Or the functional style with automatic error recording:

```java
String answer = llmTracer.traceLlm("ChatCompletion", span -> {
    span.modelName("gpt-4o-mini").inputMessage("user", msg);
    String out = callModel(msg);
    span.outputMessage("assistant", out);
    return out;
});
```

## Usage in a plain (non-Spring) Java app

```java
ArizeTracing tracing = ArizeTracing.builder()
        .spaceId(System.getenv("ARIZE_SPACE_ID"))
        .apiKey(System.getenv("ARIZE_API_KEY"))
        .projectName("my-batch-job")
        .build();

LlmTracer llmTracer = tracing.llmTracer();
// ... use llmTracer as above ...
tracing.shutdown();   // flush before exit
```

## Nesting spans

`LlmSpan` makes itself current, so spans created inside its block become children — Arize renders the tree:

```java
try (LlmSpan agent = llmTracer.span("AgentTurn", Kind.AGENT)) {
    try (LlmSpan retrieval = llmTracer.span("vector_search", Kind.RETRIEVER)) { ... }
    try (LlmSpan llm = llmTracer.llmSpan("ChatCompletion")) { ... }
}
```

## Design notes

- **No OpenInference Java SDK exists** — the conventions are plain attribute names on standard OTel spans, which is all this library does. Every span it emits is a valid OTLP span.
- The starter uses `@ConditionalOnMissingBean` throughout, so an app that already manages its own `ArizeTracing` or `LlmTracer` bean wins.
- `arize.enabled=false` disables the auto-configuration entirely — useful for local dev and tests.
- Auth headers (`space_id`, `api_key`) and the `model_id` resource attribute follow Arize's OTLP contract; only the endpoint changes for EU or an on-prem OTel Collector.
