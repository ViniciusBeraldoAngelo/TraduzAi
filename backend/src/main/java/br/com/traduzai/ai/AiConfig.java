package br.com.traduzai.ai;

import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.json.JsonMapper;

/** Escolhe o provedor de IA: Gemini quando há chave; simulado quando não há. */
@Configuration
public class AiConfig {

    private static final Logger log = LoggerFactory.getLogger(AiConfig.class);

    @Bean
    TranslationEvaluator translationEvaluator(
            JsonMapper json,
            @Value("${traduzai.gemini.api-key:}") String apiKey,
            @Value("${traduzai.gemini.model}") String model,
            @Value("${traduzai.gemini.base-url:https://generativelanguage.googleapis.com}") String baseUrl,
            @Value("${traduzai.gemini.timeout:PT90S}") Duration timeout) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("GEMINI_API_KEY não configurada: usando a correção SIMULADA. Coloque a chave no arquivo .env.");
            return new SimulatedTranslationEvaluator();
        }
        GeminiClient client = new GeminiClient(baseUrl, apiKey.strip(), model, json, timeout, 3, Duration.ofSeconds(2));
        log.info("IA configurada: Gemini, modelo {}", model);
        return new GeminiTranslationEvaluator(client, json);
    }
}
