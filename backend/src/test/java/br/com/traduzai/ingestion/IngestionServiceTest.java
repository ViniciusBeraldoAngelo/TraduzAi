package br.com.traduzai.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.traduzai.article.Article;
import br.com.traduzai.article.ArticleRepository;
import br.com.traduzai.article.ContentLevel;
import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.source.NewsSource;
import br.com.traduzai.source.NewsSourceRepository;
import br.com.traduzai.source.SourceType;
import br.com.traduzai.topic.Topic;

class IngestionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");

    private NewsProvider provider;
    private NewsSourceRepository sourceRepository;
    private ArticleRepository articleRepository;
    private IngestionService service;
    private Topic topic;

    @BeforeEach
    void setUp() {
        provider = mock(NewsProvider.class);
        when(provider.supports(SourceType.RSS)).thenReturn(true);
        sourceRepository = mock(NewsSourceRepository.class);
        articleRepository = mock(ArticleRepository.class);
        TransactionTemplate transaction = new TransactionTemplate(mock(PlatformTransactionManager.class));
        service = new IngestionService(List.of(provider), sourceRepository, articleRepository, transaction,
                Clock.fixed(NOW, ZoneOffset.UTC));
        topic = new Topic("tecnologia", "Tecnologia");
    }

    @Test
    void sourceIsDueWhenNeverFetchedOrIntervalPassed() {
        NewsSource source = rss(1L, "Feed");
        assertThat(IngestionService.isDue(source, NOW)).isTrue();

        source.setLastFetchedAt(NOW.minusSeconds(10 * 60));
        assertThat(IngestionService.isDue(source, NOW)).isFalse();

        source.setLastFetchedAt(NOW.minusSeconds(180 * 60));
        assertThat(IngestionService.isDue(source, NOW)).isTrue();
    }

    @Test
    void savesOnlyNewArticlesAndMarksSourceAsFetched() {
        NewsSource source = rss(1L, "Global Voices - Tecnologia");
        when(sourceRepository.findById(1L)).thenReturn(Optional.of(source));
        when(articleRepository.existsByExternalUrl("https://a.com/old")).thenReturn(true);
        when(provider.fetchLatest(source)).thenReturn(List.of(
                new FetchedArticle("https://a.com/old", "Old", null, "s", List.of("p"), null),
                new FetchedArticle("https://a.com/full", "Full", "Ana", "s", List.of("one", "two"), NOW),
                new FetchedArticle("https://a.com/summary", "Summary", null, "only summary", List.of(), NOW)));

        IngestionResult result = service.ingestNow(1L);

        assertThat(result.success()).isTrue();
        assertThat(result.itemsFound()).isEqualTo(3);
        assertThat(result.articlesCreated()).isEqualTo(2);
        assertThat(source.getLastFetchedAt()).isEqualTo(NOW);

        ArgumentCaptor<Article> saved = ArgumentCaptor.forClass(Article.class);
        verify(articleRepository, times(2)).save(saved.capture());
        Article full = saved.getAllValues().get(0);
        assertThat(full.getContentLevel()).isEqualTo(ContentLevel.FULL);
        assertThat(full.getParagraphs()).hasSize(2);
        assertThat(full.getAuthor()).isEqualTo("Ana");
        assertThat(full.getTopic()).isSameAs(topic);
        assertThat(saved.getAllValues().get(1).getContentLevel()).isEqualTo(ContentLevel.SUMMARY);
    }

    @Test
    void failureInOneSourceDoesNotStopTheOthers() {
        NewsSource broken = rss(1L, "Quebrado");
        NewsSource ok = rss(2L, "Funciona");
        when(sourceRepository.findByActiveTrue()).thenReturn(List.of(broken, ok));
        when(sourceRepository.findById(1L)).thenReturn(Optional.of(broken));
        when(sourceRepository.findById(2L)).thenReturn(Optional.of(ok));
        when(provider.fetchLatest(broken)).thenThrow(new FeedFetchException("O site respondeu com HTTP 503"));
        when(provider.fetchLatest(ok)).thenReturn(List.of(
                new FetchedArticle("https://b.com/1", "Novo", null, "s", List.of(), NOW)));

        List<IngestionResult> results = service.ingestAllActive();

        assertThat(results).hasSize(2);
        assertThat(results.get(0).success()).isFalse();
        assertThat(results.get(0).error()).isEqualTo("O site respondeu com HTTP 503");
        assertThat(broken.getLastFetchedAt()).isEqualTo(NOW);
        assertThat(results.get(1).success()).isTrue();
        assertThat(results.get(1).articlesCreated()).isEqualTo(1);
    }

    @Test
    void dueRunSkipsSourcesFetchedRecently() {
        NewsSource recent = rss(1L, "Recente");
        recent.setLastFetchedAt(NOW.minusSeconds(60));
        when(sourceRepository.findByActiveTrue()).thenReturn(List.of(recent));

        assertThat(service.ingestDue()).isEmpty();
        verify(provider, never()).fetchLatest(any());
    }

    @Test
    void manualSourceCannotBeFetched() {
        NewsSource manual = new NewsSource("Texto colado", SourceType.MANUAL, null, null, 180);
        when(sourceRepository.findById(9L)).thenReturn(Optional.of(manual));

        assertThatThrownBy(() -> service.ingestNow(9L)).isInstanceOf(BusinessRuleException.class);
    }

    private NewsSource rss(Long id, String name) {
        NewsSource source = new NewsSource(name, SourceType.RSS, "https://example.com/feed", topic, 180);
        ReflectionTestUtils.setField(source, "id", id);
        return source;
    }
}
