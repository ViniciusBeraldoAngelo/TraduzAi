package br.com.traduzai.source;

/** Tipo de provedor que sabe buscar notícias desta fonte. */
public enum SourceType {
    /** API do The Guardian: texto completo, uma fonte por seção. */
    GUARDIAN,
    /** Qualquer feed RSS: normalmente só título e resumo. */
    RSS,
    /** Artigos colados manualmente pelo usuário. */
    MANUAL
}
