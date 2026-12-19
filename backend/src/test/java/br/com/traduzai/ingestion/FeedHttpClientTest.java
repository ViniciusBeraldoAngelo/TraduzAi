package br.com.traduzai.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

class FeedHttpClientTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicReference<String> userAgent = new AtomicReference<>();
    private final AtomicReference<String> protocol = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/feed", exchange -> {
            userAgent.set(exchange.getRequestHeaders().getFirst("User-Agent"));
            protocol.set(exchange.getProtocol());
            byte[] body = "<rss version=\"2.0\"><channel><title>x</title></channel></rss>".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.createContext("/bad", exchange -> {
            exchange.sendResponseHeaders(400, -1);
            exchange.close();
        });
        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void downloadsWithAsciiUserAgentOverHttp11() {
        byte[] body = new FeedHttpClient().download(baseUrl + "/feed");

        assertThat(new String(body, StandardCharsets.UTF_8)).contains("<rss");
        assertThat(userAgent.get()).isEqualTo(FeedHttpClient.USER_AGENT);
        assertThat(FeedHttpClient.USER_AGENT.chars().allMatch(c -> c >= 0x20 && c < 0x7f)).isTrue();
        assertThat(protocol.get()).isEqualTo("HTTP/1.1");
    }

    @Test
    void reportsHttpErrorStatus() {
        assertThatThrownBy(() -> new FeedHttpClient().download(baseUrl + "/bad"))
                .isInstanceOf(FeedFetchException.class)
                .hasMessage("O site respondeu com HTTP 400");
    }

    @Test
    void reportsConnectionFailureWithoutNullMessage() {
        server.stop(0); // ninguém escutando na porta

        assertThatThrownBy(() -> new FeedHttpClient().download(baseUrl + "/feed"))
                .isInstanceOf(FeedFetchException.class)
                .hasMessageStartingWith("Não foi possível acessar o feed (")
                .hasMessageNotContaining("null");
    }

    @Test
    void describeFallsBackToExceptionName() {
        assertThat(FeedHttpClient.describe(new IOException())).isEqualTo("IOException");
        assertThat(FeedHttpClient.describe(new IOException("timeout"))).isEqualTo("timeout");
    }
}
