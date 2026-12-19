package br.com.traduzai.practice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.PageResponse;
import br.com.traduzai.practice.PracticeDtos.HistoryItem;

/** Lista as tentativas corrigidas, das mais novas para as mais antigas. */
@Service
public class HistoryService {

    static final int MAX_PAGE_SIZE = 50;

    private final JdbcClient jdbc;
    private final PracticeAttemptRepository attemptRepository;
    private final AttemptMapper attemptMapper;

    public HistoryService(JdbcClient jdbc, PracticeAttemptRepository attemptRepository, AttemptMapper attemptMapper) {
        this.jdbc = jdbc;
        this.attemptRepository = attemptRepository;
        this.attemptMapper = attemptMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<HistoryItem> list(TranslationDirection direction, int page, int size) {
        int safeSize = Math.clamp(size, 1, MAX_PAGE_SIZE);
        int safePage = Math.max(page, 0);
        String dir = direction == null ? "" : direction.name();

        long total = jdbc.sql("""
                        select count(*) from practice_attempt
                        where score is not null and (:dir = '' or direction = :dir)
                        """)
                .param("dir", dir)
                .query(Long.class).single();

        // Numeração e nota anterior por parágrafo (ou artigo inteiro) e sentido.
        // Tentativas cujo parágrafo ou artigo foi apagado ficam cada uma no seu grupo.
        List<Row> rows = jdbc.sql("""
                        select id, attempt_number, previous_score from (
                            select id, created_at, direction,
                                   row_number() over w as attempt_number,
                                   lag(score) over w   as previous_score
                            from practice_attempt
                            where score is not null
                            window w as (partition by case when unit = 'ARTICLE' then 'a' || coalesce(article_id, -id) else 'p' || coalesce(paragraph_id, -id) end,
                                                 direction order by created_at, id)
                        ) numbered
                        where (:dir = '' or direction = :dir)
                        order by created_at desc, id desc
                        limit :limit offset :offset
                        """)
                .param("dir", dir)
                .param("limit", safeSize)
                .param("offset", (long) safePage * safeSize)
                .query((rs, n) -> new Row(rs.getLong("id"), rs.getInt("attempt_number"),
                        rs.getBigDecimal("previous_score")))
                .list();

        Map<Long, PracticeAttempt> attempts = attemptRepository.findWithErrorsByIdIn(rows.stream().map(Row::id).toList())
                .stream().collect(Collectors.toMap(PracticeAttempt::getId, Function.identity()));

        List<HistoryItem> items = rows.stream()
                .filter(row -> attempts.containsKey(row.id()))
                .map(row -> {
                    PracticeAttempt attempt = attempts.get(row.id());
                    return new HistoryItem(
                            attempt.getArticle() == null ? null : attempt.getArticle().getId(),
                            attempt.getArticleTitle(),
                            attempt.getSourceText(),
                            row.attemptNumber(),
                            row.previousScore(),
                            attemptMapper.toResponse(attempt));
                })
                .toList();

        int totalPages = (int) ((total + safeSize - 1) / safeSize);
        return new PageResponse<>(items, safePage, safeSize, total, totalPages);
    }

    private record Row(long id, int attemptNumber, BigDecimal previousScore) {
    }
}
