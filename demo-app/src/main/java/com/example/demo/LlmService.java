package com.example.demo;

import com.example.openinference.core.OpenInferenceAttributes.Kind;
import com.example.openinference.core.Spans;
import com.example.openinference.core.Traced;
import org.springframework.stereotype.Service;

/**
 * The LLM call — a real request to the OpenAI Chat Completions endpoint via
 * {@link OpenAiChatClient}. The @Traced(LLM) span is populated with the real
 * model, messages, response content, and token usage returned by OpenAI.
 *
 * Fails fast (no mock fallback) when OPENAI_API_KEY is absent — the exception
 * is recorded on the span and the span marked ERROR by the aspect.
 */
@Service
public class LlmService {

    private final OpenAiChatClient openAi;
    private final OpenAiProperties props;

    public LlmService(OpenAiChatClient openAi, OpenAiProperties props) {
        this.openAi = openAi;
        this.props = props;
    }

    @Traced(kind = Kind.LLM, name = "ChatCompletion")
    public String complete(String userMessage, String customerContext) {
        String systemPrompt = "You are a helpful assistant for " + customerContext + ".";

        Spans.model(props.getModel(), "openai");
        Spans.invocationParameters(
                "{\"model\":\"" + props.getModel() + "\",\"temperature\":" + props.getTemperature() + "}");
        Spans.inputMessage("system", systemPrompt);
        Spans.inputMessage("user", userMessage);

        OpenAiChatClient.ChatResult result = openAi.complete(systemPrompt, userMessage);

        Spans.outputMessage("assistant", result.content());
        Spans.tokenCounts(result.promptTokens(), result.completionTokens());
        return result.content();
    }
}
