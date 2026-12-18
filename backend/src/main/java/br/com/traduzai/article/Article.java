package br.com.traduzai.article;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import br.com.traduzai.source.NewsSource;
import br.com.traduzai.topic.Topic;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "article")
public class Article {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id", nullable = false)
    private NewsSource source;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private Topic topic;

    @Column(name = "external_url", unique = true, length = 1000)
    private String externalUrl;

    @Column(nullable = false, length = 500)
    private String title;

    /** Autor(es) do texto original: as licenças Creative Commons exigem atribuição. */
    @Column(length = 300)
    private String author;

    @Column(columnDefinition = "text")
    private String summary;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_level", nullable = false, length = 10)
    private ContentLevel contentLevel;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt = Instant.now();

    @OneToMany(mappedBy = "article", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<Paragraph> paragraphs = new ArrayList<>();

    protected Article() {
    }

    public Article(NewsSource source, Topic topic, String externalUrl, String title,
                   String author, String summary, Instant publishedAt) {
        this.source = source;
        this.topic = topic;
        this.externalUrl = externalUrl;
        this.title = title;
        this.author = author;
        this.summary = summary;
        this.publishedAt = publishedAt;
        this.contentLevel = ContentLevel.SUMMARY;
    }

    /**
     * Substitui o conteúdo do artigo pelos parágrafos informados e marca o artigo
     * como texto completo.
     */
    public void replaceContent(List<String> paragraphTexts) {
        paragraphs.clear();
        for (int i = 0; i < paragraphTexts.size(); i++) {
            paragraphs.add(new Paragraph(this, i, paragraphTexts.get(i)));
        }
        contentLevel = paragraphs.isEmpty() ? ContentLevel.SUMMARY : ContentLevel.FULL;
    }

    public Long getId() {
        return id;
    }

    public NewsSource getSource() {
        return source;
    }

    public Topic getTopic() {
        return topic;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getSummary() {
        return summary;
    }

    public ContentLevel getContentLevel() {
        return contentLevel;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }

    public List<Paragraph> getParagraphs() {
        return paragraphs;
    }
}
