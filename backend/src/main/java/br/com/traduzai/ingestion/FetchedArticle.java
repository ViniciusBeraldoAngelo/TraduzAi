package br.com.traduzai.ingestion;

import java.time.Instant;
import java.util.List;

/**
 * Artigo como veio de uma fonte, já no formato único do app.
 *
 * @param paragraphs parágrafos do texto completo; vazio quando a fonte só entrega o resumo
 */
public record FetchedArticle(
        String url,
        String title,
        String author,
        String summary,
        List<String> paragraphs,
        Instant publishedAt) {

    public FetchedArticle {
        paragraphs = paragraphs == null ? List.of() : List.copyOf(paragraphs);
    }

    public boolean hasFullText() {
        return !paragraphs.isEmpty();
    }
}
