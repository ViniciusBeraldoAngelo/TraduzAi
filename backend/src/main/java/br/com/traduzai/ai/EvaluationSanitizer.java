package br.com.traduzai.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.com.traduzai.practice.ErrorType;

/**
 * Normaliza a resposta da IA antes de ela entrar no app: a saída estruturada garante o
 * formato, mas não os valores. Nota entre 0 e 10 em passos de 0,5, tipos de erro da lista
 * fechada, limites de quantidade e textos sem espaços sobrando.
 */
public final class EvaluationSanitizer {

    static final int MAX_ERRORS = 8;
    static final int MAX_ARTICLE_ERRORS = 15;
    public static final int MAX_ARTICLE_VOCABULARY = 10;
    static final int MAX_VOCABULARY = 6;
    static final int MAX_GLOSSARY_TERMS = 20;

    private EvaluationSanitizer() {
    }

    public static BigDecimal score(double raw) {
        double clamped = Double.isNaN(raw) ? 0 : Math.max(0, Math.min(10, raw));
        double half = Math.round(clamped * 2) / 2.0;
        return BigDecimal.valueOf(half).setScale(1, RoundingMode.HALF_UP);
    }

    public static ErrorType errorType(String raw) {
        if (raw == null) {
            return ErrorType.OTHER;
        }
        try {
            return ErrorType.valueOf(raw.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return ErrorType.OTHER;
        }
    }

    public static List<Evaluation.EvaluatedError> errors(List<Evaluation.EvaluatedError> raw) {
        return errors(raw, MAX_ERRORS);
    }

    public static List<Evaluation.EvaluatedError> errors(List<Evaluation.EvaluatedError> raw, int max) {
        List<Evaluation.EvaluatedError> clean = new ArrayList<>();
        for (Evaluation.EvaluatedError error : raw) {
            String explanation = text(error.explanation());
            if (explanation.isEmpty()) {
                continue;
            }
            clean.add(new Evaluation.EvaluatedError(
                    error.type() == null ? ErrorType.OTHER : error.type(),
                    text(error.excerpt()),
                    text(error.correction()),
                    explanation));
            if (clean.size() == max) {
                break;
            }
        }
        return clean;
    }

    public static List<GlossaryTerm> terms(List<GlossaryTerm> raw, int max) {
        List<GlossaryTerm> clean = new ArrayList<>();
        for (GlossaryTerm term : raw) {
            String t = text(term.term());
            String translation = text(term.translation());
            if (t.isEmpty() || translation.isEmpty()
                    || clean.stream().anyMatch(c -> c.term().equalsIgnoreCase(t))) {
                continue;
            }
            clean.add(new GlossaryTerm(t, translation));
            if (clean.size() == max) {
                break;
            }
        }
        return clean;
    }

    /** Só termos que aparecem no parágrafo: senão o modo ajuda não tem onde marcá-los. */
    public static List<GlossaryTerm> termsPresentIn(String paragraph, List<GlossaryTerm> raw) {
        String lower = paragraph.toLowerCase(Locale.ROOT);
        return terms(raw, MAX_GLOSSARY_TERMS).stream()
                .filter(term -> lower.contains(term.term().toLowerCase(Locale.ROOT)))
                .toList();
    }

    public static String text(String value) {
        return value == null ? "" : value.strip();
    }
}
