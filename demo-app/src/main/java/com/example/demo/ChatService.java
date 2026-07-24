package com.example.demo;

import com.example.openinference.core.OpenInferenceAttributes.Kind;
import com.example.openinference.core.Spans;
import com.example.openinference.core.Traced;
import org.springframework.stereotype.Service;

/**
 * The AGENT turn. It calls two other beans — {@link ToolService} and
 * {@link LlmService} — so the @Traced annotations actually proxy and nest
 * (a this.method() self-invocation would bypass the Spring AOP proxy).
 */
@Service
public class ChatService {

    private final ToolService toolService;
    private final LlmService llmService;

    public ChatService(ToolService toolService, LlmService llmService) {
        this.toolService = toolService;
        this.llmService = llmService;
    }

    @Traced(kind = Kind.AGENT, name = "AgentTurn")
    public String handle(String message) {
        Spans.attribute("metadata.demo_step", "agent_turn");
        Spans.attribute("metadata.email", "sean@arize.com");

        String customerContext = toolService.lookupCustomer("cust-42");   // -> TOOL span
        return llmService.complete(message, customerContext);             // -> LLM span
    }
}
