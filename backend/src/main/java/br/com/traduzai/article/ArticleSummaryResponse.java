package br.com.traduzai.article;

import java.time.Instant;

/** Artigo no feed: sem os parágrafos. */
public record ArticleSummaryResponse(
        Long id,
        String title,
        String author,
        String summary,
        String externalUrl,
        String sourceName,
        Long topicId,
        String topicName,
        ContentLevel contentLevel,
        Instant publishedAt) {

    public static ArticleSummaryResponse from(Article article) {
        return new ArticleSummaryResponse(
                article.getId(),
                article.getTitle(),
                article.getAuthor(),
                article.getSummary(),
                article.getExternalUrl(),
                article.getSource().getName(),
                article.getTopic().getId(),
                article.getTopic().getName(),
                article.getContentLevel(),
                article.getPublishedAt());
    }
}
