package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs with tracing disabled (no Arize creds/network) and a mocked OpenAI client
 * (no real API call), so the endpoint is exercised end-to-end fully offline.
 */
@SpringBootTest(properties = "arize.enabled=false")
@AutoConfigureMockMvc
class ChatControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    OpenAiChatClient openAiChatClient;

    @Test
    void chatReturnsOpenAiAnswer() throws Exception {
        given(openAiChatClient.complete(anyString(), anyString()))
                .willReturn(new OpenAiChatClient.ChatResult("Hello from a mocked LLM.", 12, 5));

        mockMvc.perform(post("/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Hello from a mocked LLM."));
    }
}
