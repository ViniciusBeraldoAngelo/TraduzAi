package br.com.traduzai.article;

import java.time.Instant;
import java.util.List;

/** Artigo completo, com os parágrafos na ordem. */
public record ArticleDetailResponse(
        Long id,
        String title,
        String author,
        String summary,
        String externalUrl,
        String sourceName,
        Long topicId,
        String topicName,
        ContentLevel contentLevel,
        Instant publishedAt,
        Instant fetchedAt,
        List<ParagraphResponse> paragraphs) {

    public record ParagraphResponse(Long id, int position, String text) {
    }

    public static ArticleDetailResponse from(Article article) {
        return new ArticleDetailResponse(
                article.getId(),
                article.getTitle(),
                article.getAuthor(),
                article.getSummary(),
                article.getExternalUrl(),
                article.getSource().getName(),
                article.getTopic().getId(),
                article.getTopic().getName(),
                article.getContentLevel(),
                article.getPublishedAt(),
                article.getFetchedAt(),
                article.getParagraphs().stream()
                        .map(p -> new ParagraphResponse(p.getId(), p.getPosition(), p.getTextEn()))
                        .toList());
    }
}
