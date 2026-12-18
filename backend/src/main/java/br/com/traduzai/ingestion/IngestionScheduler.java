package br.com.traduzai.ingestion;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import br.com.traduzai.article.ArticleRepository;
import br.com.traduzai.source.SourceType;

/**
 * Tarefas automáticas: busca as fontes vencidas a cada poucos minutos e, uma vez por dia,
 * apaga artigos antigos (os colados manualmente são mantidos). Desligue com
 * traduzai.ingestion.enabled=false.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "traduzai.ingestion.enabled", havingValue = "true", matchIfMissing = true)
public class IngestionScheduler {

    private static final Logger log = LoggerFactory.getLogger(IngestionScheduler.class);

    private final IngestionService ingestionService;
    private final ArticleRepository articleRepository;
    private final Clock clock;
    private final int retentionDays;

    public IngestionScheduler(IngestionService ingestionService, ArticleRepository articleRepository, Clock clock,
                              @Value("${traduzai.ingestion.retention-days:30}") int retentionDays) {
        this.ingestionService = ingestionService;
        this.articleRepository = articleRepository;
        this.clock = clock;
        this.retentionDays = retentionDays;
    }

    @Scheduled(initialDelayString = "${traduzai.ingestion.initial-delay:PT20S}",
               fixedDelayString = "${traduzai.ingestion.check-interval:PT5M}")
    public void fetchDueSources() {
        List<IngestionResult> results = ingestionService.ingestDue();
        if (!results.isEmpty()) {
            long failures = results.stream().filter(r -> !r.success()).count();
            int created = results.stream().mapToInt(IngestionResult::articlesCreated).sum();
            log.info("Busca automática: {} fontes, {} artigos novos, {} falhas", results.size(), created, failures);
        }
    }

    @Scheduled(cron = "${traduzai.ingestion.cleanup-cron:0 30 3 * * *}")
    public void deleteOldArticles() {
        Instant cutoff = clock.instant().minus(Duration.ofDays(retentionDays));
        int deleted = articleRepository.deleteFetchedBefore(cutoff, SourceType.MANUAL);
        if (deleted > 0) {
            log.info("Limpeza: {} artigos com mais de {} dias apagados", deleted, retentionDays);
        }
    }
}
