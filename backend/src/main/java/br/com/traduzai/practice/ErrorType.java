package br.com.traduzai.practice;

/**
 * Lista fechada de tipos de erro. A IA é obrigada a escolher um destes valores,
 * para que o ranking de erros frequentes seja consistente.
 */
public enum ErrorType {
    VERB_TENSE("Tempo verbal"),
    PREPOSITION("Preposição"),
    FALSE_COGNATE("Falso cognato"),
    WORD_ORDER("Ordem das palavras"),
    ARTICLE("Artigo"),
    AGREEMENT("Concordância"),
    VOCABULARY("Vocabulário"),
    SPELLING("Ortografia"),
    MEANING("Sentido ou omissão"),
    OTHER("Outro");

    private final String label;

    ErrorType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
