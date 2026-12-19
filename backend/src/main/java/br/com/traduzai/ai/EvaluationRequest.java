package br.com.traduzai.ai;

import br.com.traduzai.practice.TranslationDirection;

/**
 * O que a IA recebe para corrigir uma tradução.
 *
 * @param sourceText    texto que o aluno traduziu (inglês em EN_PT, português em PT_EN)
 * @param referenceText original em inglês, usado como referência no modo PT_EN; nulo em EN_PT
 * @param wholeArticle  o texto é o artigo inteiro (parágrafos separados por linha em branco)
 */
public record EvaluationRequest(
        TranslationDirection direction,
        String sourceText,
        String referenceText,
        String userTranslation,
        boolean wholeArticle) {

    /** Correção de um parágrafo. */
    public EvaluationRequest(TranslationDirection direction, String sourceText, String referenceText,
                             String userTranslation) {
        this(direction, sourceText, referenceText, userTranslation, false);
    }
}
