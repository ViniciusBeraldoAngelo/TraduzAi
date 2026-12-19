package br.com.traduzai.ingestion;

import java.io.IOException;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.springframework.stereotype.Component;

/** Baixa o conteúdo de um feed com timeout, limite de tamanho e User-Agent identificado. */
@Component
public class FeedHttpClient {

    static final int MAX_FEED_BYTES = 5 * 1024 * 1024;
    /** Só ASCII: cabeçalhos HTTP com acento são recusados por vários servidores e CDNs. */
    static final String USER_AGENT =
            "TraduzAi/0.1 (personal English study app; +https://github.com/ViniciusBeraldoAngelo/TraduzAi)";

    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .proxy(ProxySelector.getDefault())
            .build();

    /** Algumas exceções de rede vêm sem mensagem: usa o nome da exceção no lugar. */
    static String describe(Exception ex) {
        String message = ex.getMessage();
        return message == null || message.isBlank() ? ex.getClass().getSimpleName() : message;
    }

    public byte[] download(String url) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(20))
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml;q=0.9, */*;q=0.8")
                .header("Accept-Language", "en")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream body = response.body()) {
                if (response.statusCode() / 100 != 2) {
                    throw new FeedFetchException("O site respondeu com HTTP " + response.statusCode());
                }
                byte[] bytes = body.readNBytes(MAX_FEED_BYTES + 1);
                if (bytes.length > MAX_FEED_BYTES) {
                    throw new FeedFetchException("O feed passa do limite de 5 MB");
                }
                return bytes;
            }
        } catch (IOException ex) {
            throw new FeedFetchException("Não foi possível acessar o feed (" + describe(ex) + ")", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new FeedFetchException("Busca do feed interrompida", ex);
        }
    }
}
