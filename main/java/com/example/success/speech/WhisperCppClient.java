package com.example.success.speech;

import com.example.success.config.SpeechProperties;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.io.ByteArrayOutputStream;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Speech-to-text through a local whisper.cpp server (MIT licence, OpenAI Whisper models, MIT).
 * Audio stays on the machine. Uses only the JDK HTTP client, so no extra libraries.
 */
@Slf4j
@Component
public class WhisperCppClient implements SpeechToTextClient {

    private final RestClient restClient;
    private final SpeechProperties properties;

    public WhisperCppClient(SpeechProperties properties) {
        this.properties = properties;
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.getReadTimeout());
        this.restClient = RestClient.builder().baseUrl(properties.getBaseUrl()).requestFactory(factory).build();
        log.info("Speech-to-text: whisper.cpp at {}", properties.getBaseUrl());
    }

    @Override
    public String transcribe(byte[] wav) {
        // Built by hand so the request has a Content-Length (no chunked upload), which every server accepts.
        String boundary = "senior-care-" + UUID.randomUUID();
        byte[] body = multipart(boundary, wav);

        Response response;
        try {
            response = restClient.post()
                    .uri("/inference")
                    .contentType(MediaType.parseMediaType("multipart/form-data; boundary=" + boundary))
                    .body(body)
                    .retrieve()
                    .body(Response.class);
        } catch (RestClientResponseException e) {
            // Status only: never log bodies, they may contain what the user said.
            throw new SpeechUnavailableException("whisper.cpp returned HTTP " + e.getStatusCode().value(), e);
        } catch (RestClientException e) {
            throw new SpeechUnavailableException("whisper.cpp is unreachable", e);
        }
        if (response == null || response.error() != null || response.text() == null) {
            throw new SpeechUnavailableException("whisper.cpp returned no transcript");
        }
        return response.text();
    }

    private byte[] multipart(String boundary, byte[] wav) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(wav.length + 512);
        field(out, boundary, "response_format", "json");
        field(out, boundary, "temperature", "0.0");
        field(out, boundary, "language", properties.getLanguage());
        write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"audio.wav\"\r\n"
                + "Content-Type: audio/wav\r\n\r\n");
        out.writeBytes(wav);
        write(out, "\r\n--" + boundary + "--\r\n");
        return out.toByteArray();
    }

    private static void field(ByteArrayOutputStream out, String boundary, String name, String value) {
        write(out, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n");
    }

    private static void write(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.UTF_8));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Response(String text, String error) {
    }
}
