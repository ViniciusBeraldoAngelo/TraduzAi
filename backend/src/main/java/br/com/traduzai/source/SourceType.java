package br.com.traduzai.source;

/** Tipo de provedor que sabe buscar notícias desta fonte. */
public enum SourceType {
    /** Feed RSS ou Atom: pode trazer o texto completo ou só o resumo. */
    RSS,
    /** Artigos colados manualmente pelo usuário. */
    MANUAL
}
