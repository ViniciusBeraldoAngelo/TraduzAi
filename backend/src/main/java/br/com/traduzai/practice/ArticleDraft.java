package br.com.traduzai.practice;

import java.time.Instant;

import br.com.traduzai.article.Article;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Rascunho da tradução do artigo inteiro, salvo enquanto o usuário digita. */
@Entity
@Table(name = "article_draft")
public class ArticleDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TranslationDirection direction;

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ArticleDraft() {
    }

    public ArticleDraft(Article article, TranslationDirection direction, String text, Instant updatedAt) {
        this.article = article;
        this.direction = direction;
        this.text = text;
        this.updatedAt = updatedAt;
    }

    public void update(String newText, Instant at) {
        this.text = newText;
        this.updatedAt = at;
    }

    public String getText() {
        return text;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
