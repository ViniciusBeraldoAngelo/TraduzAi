package br.com.traduzai.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.traduzai.practice.ErrorType;

class EvaluationSanitizerTest {

    @Test
    void scoreIsClampedAndRoundedToHalfPoints() {
        assertThat(EvaluationSanitizer.score(7.74)).isEqualByComparingTo(new BigDecimal("7.5"));
        assertThat(EvaluationSanitizer.score(7.76)).isEqualByComparingTo(new BigDecimal("8.0"));
        assertThat(EvaluationSanitizer.score(12)).isEqualByComparingTo(new BigDecimal("10.0"));
        assertThat(EvaluationSanitizer.score(-3)).isEqualByComparingTo(new BigDecimal("0.0"));
        assertThat(EvaluationSanitizer.score(Double.NaN)).isEqualByComparingTo(new BigDecimal("0.0"));
    }

    @Test
    void unknownErrorTypeBecomesOther() {
        assertThat(EvaluationSanitizer.errorType("preposition")).isEqualTo(ErrorType.PREPOSITION);
        assertThat(EvaluationSanitizer.errorType("SLANG")).isEqualTo(ErrorType.OTHER);
        assertThat(EvaluationSanitizer.errorType(null)).isEqualTo(ErrorType.OTHER);
    }

    @Test
    void termsAreDeduplicatedAndLimited() {
        List<GlossaryTerm> terms = EvaluationSanitizer.terms(List.of(
                new GlossaryTerm(" run on ", "funcionar com"),
                new GlossaryTerm("RUN ON", "duplicado"),
                new GlossaryTerm("", "sem termo"),
                new GlossaryTerm("hosts", "apresentadores"),
                new GlossaryTerm("equipment", "equipamentos")), 2);

        assertThat(terms).extracting(GlossaryTerm::term).containsExactly("run on", "hosts");
    }

    @Test
    void errorsWithoutExplanationAreDropped() {
        List<Evaluation.EvaluatedError> errors = EvaluationSanitizer.errors(List.of(
                new Evaluation.EvaluatedError(ErrorType.SPELLING, "x", "y", " "),
                new Evaluation.EvaluatedError(null, null, null, "Explicação.")));

        assertThat(errors).hasSize(1);
        assertThat(errors.getFirst().type()).isEqualTo(ErrorType.OTHER);
        assertThat(errors.getFirst().excerpt()).isEmpty();
    }
}
