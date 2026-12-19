package br.com.traduzai.practice;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import br.com.traduzai.ai.GlossaryTerm;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formatos de entrada e saída da API de prática. */
public final class PracticeDtos {

    private PracticeDtos() {
    }

    public record DailyGoal(long done, int goal) {
    }

    public record ErrorResponse(ErrorType type, String excerpt, String correction, String explanation) {
    }

    public record AttemptResponse(
            Long id,
            Long paragraphId,
            TranslationDirection direction,
            String text,
            BigDecimal score,
            List<ErrorResponse> errors,
            String suggestedTranslation,
            List<GlossaryTerm> vocabulary,
            int helpUsedCount,
            Instant createdAt) {
    }

    public record SessionParagraph(
            Long id,
            int position,
            String sourceText,
            String draft,
            Instant draftUpdatedAt,
            List<AttemptResponse> attempts) {
    }

    public record PracticeSessionResponse(
            Long articleId,
            String title,
            String author,
            String sourceName,
            String externalUrl,
            TranslationDirection direction,
            List<SessionParagraph> paragraphs,
            DailyGoal dailyGoal) {
    }

    public record SubmitAttemptRequest(
            @NotNull(message = "informe o parágrafo") Long paragraphId,
            @NotNull(message = "informe o sentido da tradução") TranslationDirection direction,
            @NotBlank(message = "escreva a tradução antes de corrigir")
            @Size(max = 6000, message = "máximo de 6 mil caracteres") String text,
            @Min(value = 0, message = "valor inválido") @Max(value = 500, message = "valor inválido") Integer helpUsedCount) {
    }

    public record SubmitAttemptResponse(AttemptResponse attempt, DailyGoal dailyGoal) {
    }

    public record SaveDraftRequest(
            @NotNull(message = "informe o parágrafo") Long paragraphId,
            @NotNull(message = "informe o sentido da tradução") TranslationDirection direction,
            @NotNull(message = "informe o texto") @Size(max = 6000, message = "máximo de 6 mil caracteres") String text) {
    }

    public record DraftResponse(Instant updatedAt) {
    }

    public record ParagraphGlossary(Long paragraphId, List<GlossaryTerm> terms) {
    }
}
