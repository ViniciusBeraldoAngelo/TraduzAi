package br.com.traduzai.ai;

import java.util.List;

import br.com.traduzai.article.GlossaryLanguage;

/**
 * Tudo o que o app pede à IA. O resto do código depende só desta interface, então trocar
 * de provedor (Gemini, outro modelo, um simulado) não mexe em mais nada.
 */
public interface TranslationEvaluator {

    /** Traduz parágrafos em inglês para o português, na mesma ordem. */
    List<String> translateToPortuguese(List<String> englishParagraphs);

    /** Glossário do modo ajuda para cada parágrafo, na mesma ordem. */
    List<List<GlossaryTerm>> glossaries(List<String> paragraphs, GlossaryLanguage language);

    /** Corrige a tradução do aluno. */
    Evaluation evaluate(EvaluationRequest request);

    /** Nome mostrado nos logs e na documentação da API. */
    String providerName();
}
