package br.com.traduzai.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import br.com.traduzai.article.GlossaryLanguage;
import br.com.traduzai.practice.ErrorType;
import br.com.traduzai.practice.TranslationDirection;
import tools.jackson.databind.json.JsonMapper;

class GeminiTranslationEvaluatorTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private HttpServer server;
    private final Deque<int[]> statuses = new ArrayDeque<>();
    private final Deque<String> modelOutputs = new ArrayDeque<>();
    private final List<String> requestBodies = new ArrayList<>();
    private final List<String> requestKeys = new ArrayList<>();
    private final List<String> requestPaths = new ArrayList<>();
    private GeminiTranslationEvaluator evaluator;

    @BeforeEach
    void startFakeGemini() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requestPaths.add(exchange.getRequestURI().getPath());
            requestKeys.add(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
            requestBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            int status = statuses.isEmpty() ? 200 : statuses.poll()[0];
            String body = status == 200
                    ? json.writeValueAsString(Map.of("candidates", List.of(Map.of(
                            "finishReason", "STOP",
                            "content", Map.of("parts", List.of(
                                    Map.of("text", "pensando...", "thought", true),
                                    Map.of("text", modelOutputs.poll())))))))
                    : "{\"error\":{\"code\":" + status + ",\"message\":\"simulated\",\"status\":\"TEST\"}}";
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        GeminiClient client = new GeminiClient(baseUrl, "test-key", "gemini-test", json,
                Duration.ofSeconds(5), 3, Duration.ofMillis(10));
        evaluator = new GeminiTranslationEvaluator(client, json);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void evaluationSendsStructuredRequestAndSanitizesTheAnswer() {
        modelOutputs.add("""
                {"score": 7.3,
                 "errors": [
                   {"type": "FALSE_COGNATE", "excerpt": " linha de vida ", "correction": "apoio vital",
                    "explanation": "Lifeline aqui é figurado."},
                   {"type": "NOT_A_TYPE", "excerpt": "dividindo", "correction": "compartilhando", "explanation": "Melhor verbo."},
                   {"type": "VERB_TENSE", "excerpt": "x", "correction": "y", "explanation": "  "}
                 ],
                 "suggestedTranslation": "As rádios comunitárias se tornaram um apoio vital.",
                 "vocabulary": [{"term": "lifeline", "translation": "apoio vital"}, {"term": "LIFELINE", "translation": "dup"}]}
                """);

        Evaluation evaluation = evaluator.evaluate(new EvaluationRequest(TranslationDirection.EN_PT,
                "Community radio has become a lifeline.", null, "A rádio comunitária virou uma linha de vida."));

        assertThat(evaluation.score()).isEqualByComparingTo(new BigDecimal("7.5"));
        assertThat(evaluation.errors()).hasSize(2);
        assertThat(evaluation.errors().get(0).excerpt()).isEqualTo("linha de vida");
        assertThat(evaluation.errors().get(1).type()).isEqualTo(ErrorType.OTHER);
        assertThat(evaluation.suggestedTranslation()).startsWith("As rádios comunitárias");
        assertThat(evaluation.vocabulary()).extracting(GlossaryTerm::term).containsExactly("lifeline");

        assertThat(requestPaths).containsExactly("/v1beta/models/gemini-test:generateContent");
        assertThat(requestKeys).containsExactly("test-key");
        String body = requestBodies.getFirst();
        assertThat(body).contains("\"responseFormat\"", "\"APPLICATION_JSON\"", "\"systemInstruction\"",
                "<traducao_do_aluno>", "FALSE_COGNATE");
    }

    @Test
    void ptToEnSendsTheEnglishOriginalAsReference() {
        modelOutputs.add("{\"score\":9,\"errors\":[],\"suggestedTranslation\":\"x\",\"vocabulary\":[]}");

        evaluator.evaluate(new EvaluationRequest(TranslationDirection.PT_EN,
                "O gato dorme.", "The cat sleeps.", "The cat is sleeping."));

        assertThat(requestBodies.getFirst()).contains("português → inglês", "<original_em_ingles_para_referencia>",
                "The cat sleeps.");
    }

    @Test
    void wholeArticleAsksForMoreErrorsAndKeepsThemAboveTheParagraphLimit() {
        StringBuilder errors = new StringBuilder();
        for (int i = 0; i < 12; i++) {
            errors.append(i == 0 ? "" : ",").append("{\"type\":\"ARTICLE\",\"excerpt\":\"o\",\"correction\":\"a\",")
                    .append("\"explanation\":\"Erro ").append(i).append(".\"}");
        }
        modelOutputs.add("{\"score\":6,\"errors\":[" + errors + "],\"suggestedTranslation\":\"A.\\n\\nB.\",\"vocabulary\":[]}");

        Evaluation evaluation = evaluator.evaluate(new EvaluationRequest(TranslationDirection.EN_PT,
                "First.\n\nSecond.", null, "Primeiro.\n\nSegundo.", true));

        assertThat(evaluation.errors()).hasSize(12);
        assertThat(evaluation.suggestedTranslation()).isEqualTo("A.\n\nB.");
        assertThat(requestBodies.getFirst()).contains("ARTIGO INTEIRO", "\"maxItems\":12");
    }

    @Test
    void paragraphEvaluationKeepsTheShortLimits() {
        modelOutputs.add("{\"score\":9,\"errors\":[],\"suggestedTranslation\":\"x\",\"vocabulary\":[]}");

        evaluator.evaluate(new EvaluationRequest(TranslationDirection.EN_PT, "A.", null, "A."));

        assertThat(requestBodies.getFirst()).doesNotContain("ARTIGO INTEIRO").contains("\"maxItems\":6");
    }

    @Test
    void retriesWhenTheApiIsOverloaded() {
        statuses.add(new int[] {429});
        statuses.add(new int[] {503});
        modelOutputs.add("{\"translations\":[\"O gato dorme.\"]}");

        assertThat(evaluator.translateToPortuguese(List.of("The cat sleeps."))).containsExactly("O gato dorme.");
        assertThat(requestBodies).hasSize(3);
    }

    @Test
    void givesUpAfterThreeAttemptsWithAFriendlyMessage() {
        statuses.add(new int[] {429});
        statuses.add(new int[] {429});
        statuses.add(new int[] {429});

        assertThatThrownBy(() -> evaluator.translateToPortuguese(List.of("x")))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("Limite de uso");
    }

    @Test
    void invalidKeyIsNotRetried() {
        statuses.add(new int[] {403});

        assertThatThrownBy(() -> evaluator.translateToPortuguese(List.of("x")))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("GEMINI_API_KEY");
        assertThat(requestBodies).hasSize(1);
    }

    @Test
    void translationMustKeepTheNumberOfParagraphs() {
        modelOutputs.add("{\"translations\":[\"só um\"]}");

        assertThatThrownBy(() -> evaluator.translateToPortuguese(List.of("one", "two")))
                .isInstanceOf(AiException.class);
    }

    @Test
    void glossaryKeepsOnlyTermsThatAppearInTheParagraph() {
        modelOutputs.add("""
                {"paragraphs": [
                  {"index": 0, "terms": [{"term": "lifeline", "translation": "apoio vital"},
                                         {"term": "invented word", "translation": "?"}]},
                  {"index": 7, "terms": [{"term": "ignored", "translation": "fora do intervalo"}]}
                ]}
                """);

        List<List<GlossaryTerm>> result = evaluator.glossaries(
                List.of("Radio is a lifeline.", "Second paragraph."), GlossaryLanguage.EN);

        assertThat(result).hasSize(2);
        assertThat(result.get(0)).extracting(GlossaryTerm::term).containsExactly("lifeline");
        assertThat(result.get(1)).isEmpty();
    }

    @Test
    void malformedModelOutputBecomesAiException() {
        modelOutputs.add("isto não é json");

        assertThatThrownBy(() -> evaluator.translateToPortuguese(List.of("x")))
                .isInstanceOf(AiException.class)
                .hasMessageContaining("formato");
    }
}
