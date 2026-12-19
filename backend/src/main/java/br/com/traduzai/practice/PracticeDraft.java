package br.com.traduzai.practice;

import java.time.Instant;

import br.com.traduzai.article.Paragraph;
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

/** Rascunho da tradução de um parágrafo, salvo enquanto o usuário digita. */
@Entity
@Table(name = "practice_draft")
public class PracticeDraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paragraph_id", nullable = false)
    private Paragraph paragraph;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TranslationDirection direction;

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PracticeDraft() {
    }

    public PracticeDraft(Paragraph paragraph, TranslationDirection direction, String text, Instant updatedAt) {
        this.paragraph = paragraph;
        this.direction = direction;
        this.text = text;
        this.updatedAt = updatedAt;
    }

    public void update(String newText, Instant at) {
        this.text = newText;
        this.updatedAt = at;
    }

    public Long getId() {
        return id;
    }

    public Paragraph getParagraph() {
        return paragraph;
    }

    public TranslationDirection getDirection() {
        return direction;
    }

    public String getText() {
        return text;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
