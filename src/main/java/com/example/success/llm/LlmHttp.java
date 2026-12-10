package com.example.success.llm;

import com.example.success.config.LlmProperties;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/** Builds the RestClient used for LLM calls, using only the JDK HTTP client (no extra libraries). */
final class LlmHttp {

    private LlmHttp() {
    }

    static RestClient restClient(String baseUrl, LlmProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                // Never follow redirects: a redirect could forward prompts or the API key elsewhere.
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());

        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }
}
