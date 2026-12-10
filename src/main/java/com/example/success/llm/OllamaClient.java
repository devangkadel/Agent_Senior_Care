package com.example.success.llm;

import com.example.success.config.LlmProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/**
 * Local LLM via Ollama's {@code POST /api/chat}. Default provider: conversation data never
 * leaves the machine and there is no per-token cost.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "ollama", matchIfMissing = true)
public class OllamaClient implements LlmClient {

    private final RestClient restClient;
    private final LlmProperties properties;

    public OllamaClient(LlmProperties properties) {
        this.properties = properties;
        this.restClient = LlmHttp.restClient(properties.getOllama().getBaseUrl(), properties);
        log.info("LLM provider: Ollama, model={}", properties.getOllama().getModel());
    }

    @Override
    public String chat(List<LlmMessage> messages) {
        LlmProperties.Ollama ollama = properties.getOllama();
        ChatRequest request = new ChatRequest(
                ollama.getModel(),
                messages.stream().map(m -> new Message(m.role().apiValue(), m.content())).toList(),
                false,
                ollama.getKeepAlive(),
                new Options(properties.getMaxResponseTokens(), properties.getTemperature(), ollama.getContextWindow()));

        ChatResponse response;
        try {
            response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
        } catch (RestClientResponseException e) {
            // Log only the status: the body can echo the prompt, which contains personal data.
            throw new LlmUnavailableException("Ollama returned HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new LlmUnavailableException("Ollama is unreachable", e);
        }

        if (response == null || response.message() == null
                || response.message().content() == null || response.message().content().isBlank()) {
            throw new LlmUnavailableException("Ollama returned an empty reply");
        }
        log.debug("Ollama tokens: prompt={}, completion={}", response.promptEvalCount(), response.evalCount());
        return response.message().content().strip();
    }

    record ChatRequest(String model, List<Message> messages, boolean stream,
                       @JsonProperty("keep_alive") String keepAlive, Options options) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {
    }

    record Options(@JsonProperty("num_predict") int numPredict,
                   double temperature,
                   @JsonProperty("num_ctx") int numCtx) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(Message message,
                        @JsonProperty("prompt_eval_count") Integer promptEvalCount,
                        @JsonProperty("eval_count") Integer evalCount) {
    }
}
