package br.com.traduzai.ai;

import java.math.BigDecimal;
import java.util.List;

import br.com.traduzai.practice.ErrorType;

/** Correção de uma tradução, já validada e normalizada. */
public record Evaluation(
        BigDecimal score,
        List<EvaluatedError> errors,
        String suggestedTranslation,
        List<GlossaryTerm> vocabulary) {

    /** @param excerpt trecho copiado do texto do aluno; vazio quando o erro é uma omissão */
    public record EvaluatedError(ErrorType type, String excerpt, String correction, String explanation) {
    }
}
