package br.com.traduzai.article;

import java.time.Instant;

import org.hibernate.annotations.ColumnTransformer;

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

/**
 * Glossário de um parágrafo para o modo ajuda: palavras e expressões com a
 * tradução no contexto daquele parágrafo. Guardado como JSON porque é sempre
 * lido inteiro.
 */
@Entity
@Table(name = "glossary")
public class Glossary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paragraph_id", nullable = false)
    private Paragraph paragraph;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private GlossaryLanguage lang;

    @Column(nullable = false, columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String entries;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Glossary() {
    }

    public Glossary(Paragraph paragraph, GlossaryLanguage lang, String entries) {
        this.paragraph = paragraph;
        this.lang = lang;
        this.entries = entries;
    }

    public Long getId() {
        return id;
    }

    public Paragraph getParagraph() {
        return paragraph;
    }

    public GlossaryLanguage getLang() {
        return lang;
    }

    public String getEntries() {
        return entries;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
