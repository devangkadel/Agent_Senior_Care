package com.example.success.llm;

import com.example.success.config.LlmProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/**
 * Optional hosted provider via the OpenAI Chat Completions API. Enable with
 * {@code LLM_PROVIDER=openai} and {@code OPENAI_API_KEY}. Conversation data leaves the machine,
 * so prefer Ollama unless there is a reason not to.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "llm.provider", havingValue = "openai")
public class OpenAiClient implements LlmClient {

    private final RestClient restClient;
    private final LlmProperties properties;

    public OpenAiClient(LlmProperties properties) {
        String apiKey = properties.getOpenai().getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "llm.provider=openai requires the OPENAI_API_KEY environment variable");
        }
        String baseUrl = properties.getOpenai().getBaseUrl();
        if (!baseUrl.startsWith("https://")) {
            throw new IllegalStateException("llm.openai.base-url must use https so the API key is never sent in clear text");
        }
        this.properties = properties;
        this.restClient = LlmHttp.restClient(baseUrl, properties)
                .mutate()
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .build();
        log.info("LLM provider: OpenAI, model={}", properties.getOpenai().getModel());
    }

    @Override
    public String chat(List<LlmMessage> messages) {
        ChatRequest request = new ChatRequest(
                properties.getOpenai().getModel(),
                messages.stream().map(m -> new Message(m.role().apiValue(), m.content())).toList(),
                properties.getMaxResponseTokens(),
                properties.getTemperature());

        ChatResponse response;
        try {
            response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(ChatResponse.class);
        } catch (RestClientResponseException e) {
            throw new LlmUnavailableException("OpenAI returned HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new LlmUnavailableException("OpenAI is unreachable", e);
        }

        if (response == null || response.choices() == null || response.choices().isEmpty()
                || response.choices().get(0).message() == null
                || response.choices().get(0).message().content() == null
                || response.choices().get(0).message().content().isBlank()) {
            throw new LlmUnavailableException("OpenAI returned an empty reply");
        }
        if (response.usage() != null) {
            log.debug("OpenAI tokens: prompt={}, completion={}",
                    response.usage().promptTokens(), response.usage().completionTokens());
        }
        return response.choices().get(0).message().content().strip();
    }

    record ChatRequest(String model, List<Message> messages,
                       @JsonProperty("max_completion_tokens") int maxCompletionTokens,
                       double temperature) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usage(@JsonProperty("prompt_tokens") Integer promptTokens,
                 @JsonProperty("completion_tokens") Integer completionTokens) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices, Usage usage) {
    }
}
