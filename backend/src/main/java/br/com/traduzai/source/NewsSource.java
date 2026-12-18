package br.com.traduzai.source;

import java.time.Instant;

import br.com.traduzai.topic.Topic;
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

/** Uma fonte de notícias cadastrada (uma seção do Guardian, um feed RSS...). */
@Entity
@Table(name = "news_source")
public class NewsSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SourceType type;

    @Column(length = 500)
    private String endpoint;

    @Column(name = "external_section", length = 100)
    private String externalSection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "topic_id")
    private Topic topic;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "fetch_interval_min", nullable = false)
    private int fetchIntervalMin = 180;

    @Column(name = "last_fetched_at")
    private Instant lastFetchedAt;

    protected NewsSource() {
    }

    public NewsSource(String name, SourceType type, String endpoint, String externalSection,
                      Topic topic, int fetchIntervalMin) {
        this.name = name;
        this.type = type;
        this.endpoint = endpoint;
        this.externalSection = externalSection;
        this.topic = topic;
        this.fetchIntervalMin = fetchIntervalMin;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public SourceType getType() {
        return type;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getExternalSection() {
        return externalSection;
    }

    public void setExternalSection(String externalSection) {
        this.externalSection = externalSection;
    }

    public Topic getTopic() {
        return topic;
    }

    public void setTopic(Topic topic) {
        this.topic = topic;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getFetchIntervalMin() {
        return fetchIntervalMin;
    }

    public void setFetchIntervalMin(int fetchIntervalMin) {
        this.fetchIntervalMin = fetchIntervalMin;
    }

    public Instant getLastFetchedAt() {
        return lastFetchedAt;
    }

    public void setLastFetchedAt(Instant lastFetchedAt) {
        this.lastFetchedAt = lastFetchedAt;
    }
}
