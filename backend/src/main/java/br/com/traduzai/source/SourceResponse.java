package br.com.traduzai.source;

import java.time.Instant;

import br.com.traduzai.topic.Topic;

public record SourceResponse(
        Long id,
        String name,
        SourceType type,
        String endpoint,
        String externalSection,
        Long topicId,
        String topicName,
        boolean active,
        int fetchIntervalMin,
        Instant lastFetchedAt) {

    public static SourceResponse from(NewsSource source) {
        Topic topic = source.getTopic();
        return new SourceResponse(
                source.getId(),
                source.getName(),
                source.getType(),
                source.getEndpoint(),
                source.getExternalSection(),
                topic == null ? null : topic.getId(),
                topic == null ? null : topic.getName(),
                source.isActive(),
                source.getFetchIntervalMin(),
                source.getLastFetchedAt());
    }
}
