package com.example.demo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Thin OpenAI Chat Completions client built on Spring's {@link RestClient}.
 * Fails fast with a clear message if the API key is missing.
 */
@Component
public class OpenAiChatClient {

    /** Real content plus token usage returned by OpenAI. */
    public record ChatResult(String content, long promptTokens, long completionTokens) {}

    private final OpenAiProperties props;
    private final RestClient restClient;

    public OpenAiChatClient(OpenAiProperties props) {
        this.props = props;
        this.restClient = RestClient.builder().baseUrl(props.getBaseUrl()).build();
    }

    public ChatResult complete(String systemPrompt, String userMessage) {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "OPENAI_API_KEY is not set — cannot call the OpenAI endpoint. "
                            + "Export it (see .env.example / run-demo.sh) and retry.");
        }

        Map<String, Object> body = Map.of(
                "model", props.getModel(),
                "temperature", props.getTemperature(),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userMessage)));

        OpenAiResponse response = restClient.post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(OpenAiResponse.class);

        if (response == null || response.choices() == null || response.choices().isEmpty()) {
            throw new IllegalStateException("OpenAI returned no choices");
        }
        String content = response.choices().get(0).message().content();
        Usage usage = response.usage() != null ? response.usage() : new Usage(0, 0, 0);
        return new ChatResult(content, usage.promptTokens(), usage.completionTokens());
    }

    // --- OpenAI response shapes (only the fields we use) ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OpenAiResponse(List<Choice> choices, Usage usage) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usage(
            @JsonProperty("prompt_tokens") long promptTokens,
            @JsonProperty("completion_tokens") long completionTokens,
            @JsonProperty("total_tokens") long totalTokens) {}
}
