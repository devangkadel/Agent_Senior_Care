package com.example.success.speech;

import com.example.success.config.SpeechProperties;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Exercises the real HTTP path against a local stub of whisper.cpp's /inference (JDK HttpServer). */
class WhisperCppClientTest {

    private HttpServer server;
    private final AtomicReference<String> lastRequest = new AtomicReference<>();
    private final AtomicReference<String> lastContentType = new AtomicReference<>();
    private final AtomicReference<String> lastContentLength = new AtomicReference<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>("{\"text\":\" Hello world.\\n\"}");
    private WhisperCppClient client;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/inference", exchange -> {
            lastContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            lastContentLength.set(exchange.getRequestHeaders().getFirst("Content-Length"));
            lastRequest.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1));
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();
        SpeechProperties props = new SpeechProperties();
        props.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        props.setReadTimeout(Duration.ofSeconds(5));
        client = new WhisperCppClient(props);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsMultipartFileAndReturnsText() {
        String text = client.transcribe(WavFixtures.valid());

        assertThat(text).isEqualTo(" Hello world.\n");
        assertThat(lastContentType.get()).matches("multipart/form-data;\\s*boundary=.+");
        assertThat(lastContentLength.get()).isNotNull();
        assertThat(lastRequest.get()).contains("name=\"file\"").contains("filename=\"audio.wav\"")
                .contains("name=\"response_format\"").contains("name=\"language\"");
    }

    @Test
    void serverErrorBecomesSpeechUnavailable() {
        status.set(500);
        responseBody.set("{\"error\":\"boom\"}");
        assertThatThrownBy(() -> client.transcribe(WavFixtures.valid()))
                .isInstanceOf(SpeechUnavailableException.class).hasMessageContaining("500");
    }

    @Test
    void errorFieldBecomesSpeechUnavailable() {
        responseBody.set("{\"error\":\"failed to read audio\"}");
        assertThatThrownBy(() -> client.transcribe(WavFixtures.valid())).isInstanceOf(SpeechUnavailableException.class);
    }

    @Test
    void unreachableServerBecomesSpeechUnavailable() {
        server.stop(0);
        assertThatThrownBy(() -> client.transcribe(WavFixtures.valid())).isInstanceOf(SpeechUnavailableException.class);
    }
}
