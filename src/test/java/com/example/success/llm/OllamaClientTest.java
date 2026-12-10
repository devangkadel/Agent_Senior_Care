package com.example.success.llm;

import com.example.success.config.LlmProperties;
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
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Exercises the real HTTP path against a local stub of Ollama's /api/chat (JDK HttpServer, no extra libs). */
class OllamaClientTest {

    private HttpServer server;
    private final AtomicReference<String> lastRequestBody = new AtomicReference<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>();
    private OllamaClient client;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/chat", exchange -> {
            lastRequestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status.get(), body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        server.start();

        LlmProperties props = new LlmProperties();
        props.getOllama().setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        props.setMaxResponseTokens(128);
        props.setReadTimeout(Duration.ofSeconds(5));
        client = new OllamaClient(props);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsBoundedNonStreamingRequestAndParsesReply() {
        responseBody.set("""
                {"model":"llama3.2:3b","message":{"role":"assistant","content":"  Hello there!  "},
                 "done":true,"prompt_eval_count":42,"eval_count":7,"unknown_field":1}""");

        String reply = client.chat(List.of(LlmMessage.system("sys"), LlmMessage.user("hi")));

        assertThat(reply).isEqualTo("Hello there!");
        assertThat(lastRequestBody.get())
                .contains("\"model\":\"llama3.2:3b\"")
                .contains("\"stream\":false")
                .contains("\"num_predict\":128")
                .contains("\"num_ctx\":4096")
                .contains("\"role\":\"system\"")
                .contains("\"role\":\"user\"");
    }

    @Test
    void httpErrorBecomesLlmUnavailableWithoutBodyInMessage() {
        status.set(500);
        responseBody.set("{\"error\":\"secret internal detail\"}");

        assertThatThrownBy(() -> client.chat(List.of(LlmMessage.user("hi"))))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage("Ollama returned HTTP 500");
    }

    @Test
    void emptyReplyBecomesLlmUnavailable() {
        responseBody.set("{\"message\":{\"role\":\"assistant\",\"content\":\"  \"}}");

        assertThatThrownBy(() -> client.chat(List.of(LlmMessage.user("hi"))))
                .isInstanceOf(LlmUnavailableException.class);
    }

    @Test
    void unreachableServerBecomesLlmUnavailable() {
        server.stop(0);

        assertThatThrownBy(() -> client.chat(List.of(LlmMessage.user("hi"))))
                .isInstanceOf(LlmUnavailableException.class)
                .hasMessage("Ollama is unreachable");
    }
}
