package br.com.traduzai.article;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "paragraph")
public class Paragraph {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "article_id", nullable = false)
    private Article article;

    @Column(nullable = false)
    private int position;

    @Column(name = "text_en", nullable = false, columnDefinition = "text")
    private String textEn;

    /** Tradução para o português feita pela IA, gerada só quando o modo PT→EN é usado. */
    @Column(name = "text_pt_ai", columnDefinition = "text")
    private String textPtAi;

    protected Paragraph() {
    }

    Paragraph(Article article, int position, String textEn) {
        this.article = article;
        this.position = position;
        this.textEn = textEn;
    }

    public Long getId() {
        return id;
    }

    public Article getArticle() {
        return article;
    }

    public int getPosition() {
        return position;
    }

    public String getTextEn() {
        return textEn;
    }

    public String getTextPtAi() {
        return textPtAi;
    }

    public void setTextPtAi(String textPtAi) {
        this.textPtAi = textPtAi;
    }
}
