package br.com.traduzai.ai;

/** Palavra ou expressão com a tradução no contexto em que aparece. */
public record GlossaryTerm(String term, String translation) {
}
