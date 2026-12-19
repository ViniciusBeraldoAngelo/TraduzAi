package br.com.traduzai.practice;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.ColumnTransformer;

import br.com.traduzai.article.Article;
import br.com.traduzai.article.Paragraph;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Uma tradução enviada pelo usuário e a correção da IA. O texto praticado e o
 * título são copiados para cá, então o histórico sobrevive à limpeza de artigos.
 */
@Entity
@Table(name = "practice_attempt")
public class PracticeAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "article_id")
    private Article article;

    /** Nulo quando a prática foi do artigo inteiro. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paragraph_id")
    private Paragraph paragraph;

    @Column(name = "article_title", nullable = false, length = 500)
    private String articleTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TranslationDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PracticeUnit unit;

    @Column(name = "source_text", nullable = false, columnDefinition = "text")
    private String sourceText;

    @Column(name = "user_translation", nullable = false, columnDefinition = "text")
    private String userTranslation;

    @Column(precision = 3, scale = 1)
    private BigDecimal score;

    @Column(name = "suggested_translation", columnDefinition = "text")
    private String suggestedTranslation;

    @Column(name = "vocab_suggestions", columnDefinition = "jsonb")
    @ColumnTransformer(write = "?::jsonb")
    private String vocabSuggestions;

    @Column(name = "help_used_count", nullable = false)
    private int helpUsedCount;

    /** Parágrafos que a tentativa cobre: 1, ou todos os do artigo no modo artigo inteiro. */
    @Column(name = "paragraph_count", nullable = false)
    private int paragraphCount = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AttemptError> errors = new ArrayList<>();

    protected PracticeAttempt() {
    }

    public PracticeAttempt(Article article, Paragraph paragraph, TranslationDirection direction,
                           PracticeUnit unit, String sourceText, String userTranslation,
                           int helpUsedCount) {
        this.article = article;
        this.paragraph = paragraph;
        this.articleTitle = article.getTitle();
        this.direction = direction;
        this.unit = unit;
        this.sourceText = sourceText;
        this.userTranslation = userTranslation;
        this.helpUsedCount = helpUsedCount;
    }

    /** Tentativa do artigo inteiro: sem parágrafo, contando todos os parágrafos dele. */
    public static PracticeAttempt wholeArticle(Article article, TranslationDirection direction, String sourceText,
                                               String userTranslation, int helpUsedCount, int paragraphCount) {
        PracticeAttempt attempt = new PracticeAttempt(article, null, direction, PracticeUnit.ARTICLE,
                sourceText, userTranslation, helpUsedCount);
        attempt.paragraphCount = Math.max(1, paragraphCount);
        return attempt;
    }

    /** Registra o resultado da correção feita pela IA. */
    public void applyCorrection(BigDecimal score, String suggestedTranslation, String vocabSuggestions,
                                List<AttemptError> newErrors) {
        this.score = score;
        this.suggestedTranslation = suggestedTranslation;
        this.vocabSuggestions = vocabSuggestions;
        this.errors.clear();
        for (AttemptError error : newErrors) {
            error.attachTo(this);
            this.errors.add(error);
        }
    }

    public Long getId() {
        return id;
    }

    public Article getArticle() {
        return article;
    }

    public Paragraph getParagraph() {
        return paragraph;
    }

    public String getArticleTitle() {
        return articleTitle;
    }

    public TranslationDirection getDirection() {
        return direction;
    }

    public PracticeUnit getUnit() {
        return unit;
    }

    public String getSourceText() {
        return sourceText;
    }

    public String getUserTranslation() {
        return userTranslation;
    }

    public BigDecimal getScore() {
        return score;
    }

    public String getSuggestedTranslation() {
        return suggestedTranslation;
    }

    public String getVocabSuggestions() {
        return vocabSuggestions;
    }

    public int getParagraphCount() {
        return paragraphCount;
    }

    public int getHelpUsedCount() {
        return helpUsedCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<AttemptError> getErrors() {
        return errors;
    }
}
