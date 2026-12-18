package br.com.traduzai.source;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.topic.Topic;
import br.com.traduzai.topic.TopicService;

class NewsSourceServiceTest {

    private NewsSourceRepository repository;
    private NewsSourceService service;

    @BeforeEach
    void setUp() {
        repository = mock(NewsSourceRepository.class);
        TopicService topicService = mock(TopicService.class);
        service = new NewsSourceService(repository, topicService);

        Topic esports = new Topic("esports", "E-sports");
        ReflectionTestUtils.setField(esports, "id", 8L);
        when(topicService.getEntity(8L)).thenReturn(esports);
        when(repository.save(any(NewsSource.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void createsRssSourceWithDefaultInterval() {
        SourceResponse created = service.create(new CreateSourceRequest(
                " HLTV ", SourceType.RSS, "https://www.hltv.org/rss/news", 8L, null));

        assertThat(created.name()).isEqualTo("HLTV");
        assertThat(created.topicName()).isEqualTo("E-sports");
        assertThat(created.fetchIntervalMin()).isEqualTo(NewsSourceService.DEFAULT_FETCH_INTERVAL_MIN);
        assertThat(created.active()).isTrue();
    }

    @Test
    void acceptsAtomFeedAsRssSource() {
        SourceResponse created = service.create(new CreateSourceRequest(
                "The Conversation", SourceType.RSS, "https://theconversation.com/us/articles.atom", 8L, 60));

        assertThat(created.endpoint()).endsWith(".atom");
        assertThat(created.fetchIntervalMin()).isEqualTo(60);
    }

    @Test
    void rejectsRssWithoutValidUrl() {
        assertThatThrownBy(() -> service.create(new CreateSourceRequest(
                "Feed", SourceType.RSS, "not a url", 8L, null)))
                .isInstanceOf(BusinessRuleException.class);

        verify(repository, never()).save(any());
    }

    @Test
    void rejectsRssWithoutEndpoint() {
        assertThatThrownBy(() -> service.create(new CreateSourceRequest(
                "Feed", SourceType.RSS, "   ", 8L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("endpoint");
    }

    @Test
    void rejectsRssSourceWithoutTopic() {
        assertThatThrownBy(() -> service.create(new CreateSourceRequest(
                "Feed", SourceType.RSS, "https://globalvoices.org/feed/", null, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("topicId");
    }

    @Test
    void rejectsCreatingAnotherManualSource() {
        assertThatThrownBy(() -> service.create(new CreateSourceRequest(
                "Outra", SourceType.MANUAL, null, null, null)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
