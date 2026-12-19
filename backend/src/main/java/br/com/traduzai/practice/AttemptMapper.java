package br.com.traduzai.practice;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Component;

import br.com.traduzai.ai.GlossaryTerm;
import br.com.traduzai.practice.PracticeDtos.AttemptResponse;
import br.com.traduzai.practice.PracticeDtos.ErrorResponse;
import tools.jackson.databind.json.JsonMapper;

/** Converte tentativas gravadas para o formato da API. */
@Component
public class AttemptMapper {

    private final JsonMapper json;

    public AttemptMapper(JsonMapper json) {
        this.json = json;
    }

    public AttemptResponse toResponse(PracticeAttempt attempt) {
        return new AttemptResponse(
                attempt.getId(),
                attempt.getParagraph() == null ? null : attempt.getParagraph().getId(),
                attempt.getDirection(),
                attempt.getUserTranslation(),
                attempt.getScore(),
                attempt.getErrors().stream()
                        .map(e -> new ErrorResponse(e.getErrorType(), e.getExcerpt(), e.getCorrection(), e.getExplanation()))
                        .toList(),
                attempt.getSuggestedTranslation(),
                readTerms(attempt.getVocabSuggestions()),
                attempt.getHelpUsedCount(),
                attempt.getCreatedAt(),
                attempt.getUnit(),
                attempt.getParagraphCount());
    }

    public List<GlossaryTerm> readTerms(String jsonArray) {
        if (jsonArray == null || jsonArray.isBlank()) {
            return List.of();
        }
        return Arrays.asList(json.readValue(jsonArray, GlossaryTerm[].class));
    }
}
