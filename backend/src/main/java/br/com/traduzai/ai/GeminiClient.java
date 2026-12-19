package br.com.traduzai.ai;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Chamada de baixo nível à API generateContent do Gemini com saída estruturada (JSON Schema).
 * Tenta de novo, com espera crescente, quando a API está sobrecarregada (429/5xx) ou demora demais.
 */
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);
    private static final Set<Integer> RETRYABLE = Set.of(429, 500, 502, 503, 504);

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final JsonMapper json;
    private final Duration timeout;
    private final int maxAttempts;
    private final Duration backoff;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .proxy(ProxySelector.getDefault())
            .build();

    public GeminiClient(String baseUrl, String apiKey, String model, JsonMapper json,
                        Duration timeout, int maxAttempts, Duration backoff) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.json = json;
        this.timeout = timeout;
        this.maxAttempts = maxAttempts;
        this.backoff = backoff;
    }

    public String model() {
        return model;
    }

    /** Envia o pedido e devolve o texto JSON gerado pelo modelo, já no formato do schema. */
    public String generateJson(String systemInstruction, String prompt, Map<String, Object> schema) {
        String body = json.writeValueAsString(Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", systemInstruction))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "responseFormat", Map.of("text", Map.of("mimeType", "APPLICATION_JSON", "schema", schema)))));

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1beta/models/" + model + ":generateContent"))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        AiException lastError = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (attempt > 1) {
                sleep(backoff.multipliedBy(attempt - 1));
            }
            HttpResponse<String> response;
            try {
                response = http.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (IOException ex) {
                log.warn("Gemini sem resposta (tentativa {}/{}): {}", attempt, maxAttempts, ex.toString());
                lastError = new AiException("A IA demorou demais para responder. Tente de novo.", ex);
                continue;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new AiException("Pedido à IA interrompido", ex);
            }

            int status = response.statusCode();
            if (status == 200) {
                return extractText(response.body());
            }
            String apiMessage = errorMessage(response.body());
            log.warn("Gemini respondeu HTTP {} (tentativa {}/{}): {}", status, attempt, maxAttempts, apiMessage);
            if (!RETRYABLE.contains(status)) {
                throw new AiException(describeFatal(status, apiMessage));
            }
            lastError = new AiException(status == 429
                    ? "Limite de uso da IA atingido. Espere um minuto e tente de novo."
                    : "A IA está indisponível agora (HTTP " + status + "). Tente de novo em instantes.");
        }
        throw Objects.requireNonNull(lastError);
    }

    private String extractText(String responseBody) {
        GeminiResponse response;
        try {
            response = json.readValue(responseBody, GeminiResponse.class);
        } catch (JacksonException ex) {
            throw new AiException("Resposta da IA em formato inesperado", ex);
        }
        if (response.candidates() == null || response.candidates().isEmpty()) {
            String reason = response.promptFeedback() == null ? null : response.promptFeedback().blockReason();
            throw new AiException("A IA não devolveu resposta" + (reason == null ? "" : " (bloqueio: " + reason + ")"));
        }
        Candidate candidate = response.candidates().getFirst();
        String text = candidate.content() == null || candidate.content().parts() == null
                ? ""
                : candidate.content().parts().stream()
                        .filter(part -> !Boolean.TRUE.equals(part.thought()) && part.text() != null)
                        .map(Part::text)
                        .collect(Collectors.joining());
        if (text.isBlank()) {
            throw new AiException("A IA devolveu uma resposta vazia (" + candidate.finishReason() + ")");
        }
        return text;
    }

    private String errorMessage(String responseBody) {
        try {
            ErrorResponse error = json.readValue(responseBody, ErrorResponse.class);
            return error.error() == null ? responseBody : error.error().status() + ": " + error.error().message();
        } catch (JacksonException ex) {
            return responseBody.length() > 200 ? responseBody.substring(0, 200) : responseBody;
        }
    }

    private static String describeFatal(int status, String apiMessage) {
        if (status == 400 && apiMessage.contains("API_KEY") || status == 401 || status == 403) {
            return "A chave do Gemini é inválida ou não tem permissão. Confira GEMINI_API_KEY no arquivo .env.";
        }
        if (status == 404) {
            return "Modelo do Gemini não encontrado. Confira GEMINI_MODEL no arquivo .env.";
        }
        return "A IA recusou o pedido (HTTP " + status + ").";
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiException("Pedido à IA interrompido", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeminiResponse(List<Candidate> candidates, PromptFeedback promptFeedback) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Candidate(Content content, String finishReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Content(List<Part> parts) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Part(String text, Boolean thought) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record PromptFeedback(String blockReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErrorResponse(ErrorBody error) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErrorBody(int code, String message, String status) {
    }
}
