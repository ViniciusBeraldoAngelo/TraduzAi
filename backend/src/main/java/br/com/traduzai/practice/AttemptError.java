package br.com.traduzai.practice;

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

/** Um erro apontado pela IA em uma tradução. */
@Entity
@Table(name = "attempt_error")
public class AttemptError {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private PracticeAttempt attempt;

    @Enumerated(EnumType.STRING)
    @Column(name = "error_type", nullable = false, length = 30)
    private ErrorType errorType;

    @Column(nullable = false, columnDefinition = "text")
    private String excerpt;

    @Column(columnDefinition = "text")
    private String correction;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    protected AttemptError() {
    }

    public AttemptError(ErrorType errorType, String excerpt, String correction, String explanation) {
        this.errorType = errorType;
        this.excerpt = excerpt;
        this.correction = correction;
        this.explanation = explanation;
    }

    void attachTo(PracticeAttempt attempt) {
        this.attempt = attempt;
    }

    public Long getId() {
        return id;
    }

    public PracticeAttempt getAttempt() {
        return attempt;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public String getCorrection() {
        return correction;
    }

    public String getExplanation() {
        return explanation;
    }
}
