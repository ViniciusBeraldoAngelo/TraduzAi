package br.com.traduzai.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

import br.com.traduzai.article.GlossaryLanguage;
import br.com.traduzai.practice.ErrorType;
import br.com.traduzai.practice.TranslationDirection;

/**
 * Provedor usado quando não há chave do Gemini (desenvolvimento e testes). Responde na hora,
 * de forma previsível, e deixa claro nas respostas que é uma simulação.
 */
public class SimulatedTranslationEvaluator implements TranslationEvaluator {

    static final String MARK = "[simulado] ";

    @Override
    public String providerName() {
        return "Simulado (sem GEMINI_API_KEY)";
    }

    @Override
    public List<String> translateToPortuguese(List<String> englishParagraphs) {
        return englishParagraphs.stream().map(p -> MARK + p).toList();
    }

    @Override
    public List<List<GlossaryTerm>> glossaries(List<String> paragraphs, GlossaryLanguage language) {
        List<List<GlossaryTerm>> result = new ArrayList<>();
        for (String paragraph : paragraphs) {
            List<String> words = Arrays.stream(paragraph.replace(MARK, "").split("[^\\p{L}'-]+"))
                    .filter(w -> w.length() >= 6)
                    .collect(LinkedHashSet<String>::new, LinkedHashSet::add, LinkedHashSet::addAll)
                    .stream()
                    .sorted(Comparator.comparingInt(String::length).reversed())
                    .limit(5)
                    .toList();
            result.add(words.stream().map(w -> new GlossaryTerm(w, "(tradução simulada de \"" + w + "\")")).toList());
        }
        return result;
    }

    @Override
    public Evaluation evaluate(EvaluationRequest request) {
        String translation = request.userTranslation().strip();
        double ratio = (double) translation.length() / Math.max(1, request.sourceText().length());
        List<Evaluation.EvaluatedError> errors = new ArrayList<>();
        double score = 9.0;
        if (ratio < 0.6) {
            score = 5.5;
            errors.add(new Evaluation.EvaluatedError(ErrorType.MEANING, "", "",
                    "Correção simulada: a tradução parece bem mais curta que o original. Confira se faltou algum trecho."));
        }
        String firstWord = translation.split("\\s+")[0];
        if (!firstWord.isEmpty()) {
            errors.add(new Evaluation.EvaluatedError(ErrorType.OTHER, firstWord, firstWord,
                    "Correção simulada: configure GEMINI_API_KEY para receber a correção real da IA."));
        }
        String suggested = request.direction() == TranslationDirection.PT_EN && request.referenceText() != null
                ? request.referenceText()
                : MARK + request.sourceText();
        return new Evaluation(EvaluationSanitizer.score(score), errors, suggested, List.of());
    }

}
