package com.example.success.controller;

import com.example.success.llm.LlmClient;
import com.example.success.llm.LlmUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full application context with only the LLM replaced, so no Ollama is needed. */
@SpringBootTest
@AutoConfigureMockMvc
class ChatControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private LlmClient llmClient;

    @Test
    void healthReturnsUp() throws Exception {
        mvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void chatReturnsReplyEmotionAndEscalationFlag() throws Exception {
        when(llmClient.chat(anyList())).thenReturn("I'm here with you. What did you do today?");

        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-1\",\"message\":\"I feel lonely today\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("I'm here with you. What did you do today?"))
                .andExpect(jsonPath("$.emotion").value("LONELY"))
                .andExpect(jsonPath("$.escalated").value(false));
    }

    @Test
    void crisisMessageIsEscalatedAndSkipsLlm() throws Exception {
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"user-2\",\"message\":\"I have chest pain\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.escalated").value(true))
                .andExpect(jsonPath("$.response").value(containsString("112")));
        verify(llmClient, never()).chat(anyList());
    }

    @Test
    void invalidRequestReturnsProblemDetailWithoutEchoingInput() throws Exception {
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"bad id\\nINJECTED\",\"message\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.userId").exists())
                .andExpect(jsonPath("$.errors.message").exists())
                .andExpect(content().string(not(containsString("INJECTED"))));
    }

    @Test
    void tooLongMessageIsRejected() throws Exception {
        String longMessage = "a".repeat(1001);
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"u1\",\"message\":\"" + longMessage + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    void llmOutageReturns503WithFriendlyMessage() throws Exception {
        when(llmClient.chat(anyList())).thenThrow(new LlmUnavailableException("Ollama is unreachable"));

        mvc.perform(post("/api/v1/chat").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":\"u3\",\"message\":\"Hello\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.detail").value(containsString("try again")))
                .andExpect(content().string(not(containsString("Ollama"))));
    }
}
