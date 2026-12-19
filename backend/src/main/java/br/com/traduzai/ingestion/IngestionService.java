package br.com.traduzai.ingestion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.traduzai.article.Article;
import br.com.traduzai.article.ArticleRepository;
import br.com.traduzai.common.BusinessRuleException;
import br.com.traduzai.common.NotFoundException;
import br.com.traduzai.source.NewsSource;
import br.com.traduzai.source.NewsSourceRepository;
import br.com.traduzai.source.SourceType;

/**
 * Busca notícias das fontes e grava os artigos novos. A chamada de rede acontece fora
 * da transação; só a gravação é transacional. Falha em uma fonte não afeta as outras.
 */
@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);
    static final int MAX_URL_LENGTH = 1000;

    private final List<NewsProvider> providers;
    private final NewsSourceRepository sourceRepository;
    private final ArticleRepository articleRepository;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public IngestionService(List<NewsProvider> providers, NewsSourceRepository sourceRepository,
                            ArticleRepository articleRepository, TransactionTemplate transaction, Clock clock) {
        this.providers = providers;
        this.sourceRepository = sourceRepository;
        this.articleRepository = articleRepository;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** Busca uma fonte agora, mesmo que o intervalo dela não tenha passado. */
    public IngestionResult ingestNow(Long sourceId) {
        NewsSource source = sourceRepository.findById(sourceId)
                .orElseThrow(() -> new NotFoundException("Fonte", sourceId));
        if (source.getType() == SourceType.MANUAL) {
            throw new BusinessRuleException("A fonte de texto colado não tem o que buscar");
        }
        return ingest(source);
    }

    /** Busca agora todas as fontes ativas. */
    public List<IngestionResult> ingestAllActive() {
        return fetchableSources().stream().map(this::ingest).toList();
    }

    /** Busca só as fontes ativas cujo intervalo já passou (usado pelo agendamento). */
    public List<IngestionResult> ingestDue() {
        Instant now = clock.instant();
        return fetchableSources().stream()
                .filter(source -> isDue(source, now))
                .map(this::ingest)
                .toList();
    }

    static boolean isDue(NewsSource source, Instant now) {
        Instant last = source.getLastFetchedAt();
        return last == null || !last.plus(Duration.ofMinutes(source.getFetchIntervalMin())).isAfter(now);
    }

    private List<NewsSource> fetchableSources() {
        return sourceRepository.findByActiveTrue().stream()
                .filter(source -> source.getType() != SourceType.MANUAL)
                .toList();
    }

    private IngestionResult ingest(NewsSource source) {
        NewsProvider provider = providers.stream()
                .filter(p -> p.supports(source.getType()))
                .findFirst()
                .orElse(null);
        if (provider == null) {
            return IngestionResult.failure(source.getId(), source.getName(), "Nenhum provedor para o tipo " + source.getType());
        }

        List<FetchedArticle> items;
        try {
            items = provider.fetchLatest(source);
        } catch (RuntimeException ex) {
            log.warn("Falha ao buscar a fonte {} ({}): {}", source.getName(), source.getEndpoint(), ex.getMessage());
            log.debug("Detalhe da falha na fonte {}", source.getName(), ex);
            markFetched(source.getId());
            String message = ex instanceof FeedFetchException ? ex.getMessage() : "Erro inesperado ao ler o feed";
            return IngestionResult.failure(source.getId(), source.getName(), message);
        }

        Integer created = transaction.execute(status -> saveNewArticles(source.getId(), items));
        log.info("Fonte {}: {} itens, {} artigos novos", source.getName(), items.size(), created);
        return IngestionResult.success(source.getId(), source.getName(), items.size(), created == null ? 0 : created);
    }

    private int saveNewArticles(Long sourceId, List<FetchedArticle> items) {
        NewsSource source = sourceRepository.findById(sourceId).orElseThrow();
        int created = 0;
        for (FetchedArticle item : items) {
            if (item.url().length() > MAX_URL_LENGTH || articleRepository.existsByExternalUrl(item.url())) {
                continue;
            }
            Article article = new Article(source, source.getTopic(), item.url(), item.title(),
                    item.author(), item.summary(), item.publishedAt());
            if (item.hasFullText()) {
                article.replaceContent(item.paragraphs());
            }
            articleRepository.save(article);
            created++;
        }
        source.setLastFetchedAt(clock.instant());
        return created;
    }

    private void markFetched(Long sourceId) {
        transaction.executeWithoutResult(status ->
                sourceRepository.findById(sourceId).ifPresent(s -> s.setLastFetchedAt(clock.instant())));
    }
}
