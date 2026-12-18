package br.com.traduzai.topic;

public record TopicResponse(Long id, String slug, String name, boolean selected) {

    public static TopicResponse from(Topic topic) {
        return new TopicResponse(topic.getId(), topic.getSlug(), topic.getName(), topic.isSelected());
    }
}
