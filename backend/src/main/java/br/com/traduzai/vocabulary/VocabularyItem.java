package br.com.traduzai.vocabulary;

import java.time.Instant;

import br.com.traduzai.practice.PracticeAttempt;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Palavra ou expressão salva pelo usuário. O termo é único, sem diferenciar maiúsculas. */
@Entity
@Table(name = "vocabulary_item")
public class VocabularyItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String term;

    @Column(nullable = false, length = 300)
    private String translation;

    @Column(name = "example_sentence", columnDefinition = "text")
    private String exampleSentence;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id")
    private PracticeAttempt attempt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected VocabularyItem() {
    }

    public VocabularyItem(String term, String translation, String exampleSentence, PracticeAttempt attempt) {
        this.term = term;
        this.translation = translation;
        this.exampleSentence = exampleSentence;
        this.attempt = attempt;
    }

    public Long getId() {
        return id;
    }

    public String getTerm() {
        return term;
    }

    public String getTranslation() {
        return translation;
    }

    public String getExampleSentence() {
        return exampleSentence;
    }

    public PracticeAttempt getAttempt() {
        return attempt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
