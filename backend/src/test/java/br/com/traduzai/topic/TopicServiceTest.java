package br.com.traduzai.topic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.traduzai.common.NotFoundException;

class TopicServiceTest {

    private TopicRepository repository;
    private TopicService service;
    private Topic tecnologia;
    private Topic esports;

    @BeforeEach
    void setUp() {
        repository = mock(TopicRepository.class);
        service = new TopicService(repository);

        tecnologia = topic(1L, "tecnologia", "Tecnologia");
        esports = topic(2L, "esports", "E-sports");
        esports.setSelected(true);
        when(repository.findAllByOrderByNameAsc()).thenReturn(List.of(esports, tecnologia));
    }

    @Test
    void updateSelectionMarksOnlyTheInformedTopics() {
        List<TopicResponse> result = service.updateSelection(Set.of(1L));

        assertThat(tecnologia.isSelected()).isTrue();
        assertThat(esports.isSelected()).isFalse();
        assertThat(result).extracting(TopicResponse::slug, TopicResponse::selected)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("esports", false),
                        org.assertj.core.groups.Tuple.tuple("tecnologia", true));
    }

    @Test
    void updateSelectionWithEmptySetClearsEverything() {
        service.updateSelection(Set.of());

        assertThat(tecnologia.isSelected()).isFalse();
        assertThat(esports.isSelected()).isFalse();
    }

    @Test
    void updateSelectionRejectsUnknownTopic() {
        assertThatThrownBy(() -> service.updateSelection(Set.of(1L, 99L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");

        assertThat(tecnologia.isSelected()).isFalse();
        assertThat(esports.isSelected()).isTrue();
    }

    private static Topic topic(Long id, String slug, String name) {
        Topic topic = new Topic(slug, name);
        ReflectionTestUtils.setField(topic, "id", id);
        return topic;
    }
}
