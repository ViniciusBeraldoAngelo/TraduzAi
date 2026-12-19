package br.com.traduzai.stats;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.traduzai.common.PracticeCalendar;
import br.com.traduzai.practice.ErrorType;
import br.com.traduzai.practice.PracticeAttemptRepository;
import br.com.traduzai.practice.PracticeDtos.DailyGoal;
import br.com.traduzai.practice.TranslationDirection;
import br.com.traduzai.settings.SettingsService;
import br.com.traduzai.stats.StatsDtos.DayStat;
import br.com.traduzai.stats.StatsDtos.ErrorExample;
import br.com.traduzai.stats.StatsDtos.ErrorStat;
import br.com.traduzai.stats.StatsDtos.PeriodTotals;
import br.com.traduzai.stats.StatsDtos.StatsSummary;
import br.com.traduzai.vocabulary.VocabularyItemRepository;

/**
 * Painel de evolução. Um "parágrafo praticado" é um par (parágrafo, sentido)
 * corrigido pelo menos uma vez no dia, a mesma regra da meta diária; um artigo
 * inteiro corrigido conta todos os parágrafos dele.
 */
@Service
public class StatsService {

    static final int MIN_DAYS = 7;
    static final int MAX_DAYS = 365;

    private final JdbcClient jdbc;
    private final PracticeCalendar calendar;
    private final SettingsService settingsService;
    private final PracticeAttemptRepository attemptRepository;
    private final VocabularyItemRepository vocabularyRepository;

    public StatsService(JdbcClient jdbc, PracticeCalendar calendar, SettingsService settingsService,
                        PracticeAttemptRepository attemptRepository, VocabularyItemRepository vocabularyRepository) {
        this.jdbc = jdbc;
        this.calendar = calendar;
        this.settingsService = settingsService;
        this.attemptRepository = attemptRepository;
        this.vocabularyRepository = vocabularyRepository;
    }

    @Transactional(readOnly = true)
    public StatsSummary summary(int requestedDays, TranslationDirection direction) {
        int days = Math.clamp(requestedDays, MIN_DAYS, MAX_DAYS);
        LocalDate today = calendar.today();
        LocalDate firstDay = today.minusDays(days - 1L);
        Instant since = calendar.startOf(firstDay);
        String zone = calendar.zone().getId();
        String dir = direction == null ? "" : direction.name();

        Map<LocalDate, DayStat> byDay = new HashMap<>();
        jdbc.sql("""
                        with attempts as (
                            select (created_at at time zone :zone)::date as day, score, paragraph_count, direction,
                                   case when unit = 'ARTICLE' then 'a' || coalesce(article_id, -id) else 'p' || coalesce(paragraph_id, -id) end as unit_key
                            from practice_attempt
                            where score is not null and created_at >= :since and (:dir = '' or direction = :dir)
                        ),
                        units as (
                            select day, max(paragraph_count) as weight
                            from attempts group by day, unit_key, direction
                        )
                        select a.day, u.paragraphs, a.attempts, a.average_score
                        from (select day, count(*) as attempts, avg(score) as average_score
                              from attempts group by day) a
                        join (select day, sum(weight) as paragraphs from units group by day) u on u.day = a.day
                        """)
                .param("zone", zone)
                .param("since", Timestamp.from(since))
                .param("dir", dir)
                .query((rs, n) -> new DayStat(rs.getObject("day", LocalDate.class), rs.getLong("paragraphs"),
                        rs.getLong("attempts"), round(rs.getBigDecimal("average_score"))))
                .list()
                .forEach(stat -> byDay.put(stat.date(), stat));

        List<DayStat> daily = new ArrayList<>(days);
        for (LocalDate day = firstDay; !day.isAfter(today); day = day.plusDays(1)) {
            daily.add(byDay.getOrDefault(day, new DayStat(day, 0, 0, null)));
        }

        PeriodTotals period = jdbc.sql("""
                        with attempts as (
                            select (created_at at time zone :zone)::date as day, score, paragraph_count, direction,
                                   case when unit = 'ARTICLE' then 'a' || coalesce(article_id, -id) else 'p' || coalesce(paragraph_id, -id) end as unit_key
                            from practice_attempt
                            where score is not null and created_at >= :since and (:dir = '' or direction = :dir)
                        )
                        select (select count(*) from attempts) as attempts,
                               (select coalesce(sum(weight), 0) from (
                                    select max(paragraph_count) as weight from attempts
                                    group by day, unit_key, direction) units) as paragraphs,
                               (select avg(score) from attempts) as average_score,
                               (select count(distinct day) from attempts) as practiced_days
                        """)
                .param("zone", zone)
                .param("since", Timestamp.from(since))
                .param("dir", dir)
                .query((rs, n) -> new PeriodTotals(rs.getLong("attempts"), rs.getLong("paragraphs"),
                        round(rs.getBigDecimal("average_score")), rs.getLong("practiced_days")))
                .single();

        List<LocalDate> practicedDays = jdbc.sql("""
                        select distinct (created_at at time zone :zone)::date as day
                        from practice_attempt where score is not null
                        """)
                .param("zone", zone)
                .query((rs, n) -> rs.getObject("day", LocalDate.class))
                .list();

        DailyGoal todayGoal = new DailyGoal(attemptRepository.countParagraphsPracticedSince(calendar.startOf(today)),
                settingsService.dailyGoal());

        return new StatsSummary(days, direction, todayGoal, StreakCalculator.calculate(practicedDays, today),
                period, vocabularyRepository.count(), daily, errors(since, dir));
    }

    private List<ErrorStat> errors(Instant since, String dir) {
        Map<ErrorType, ErrorExample> latest = new HashMap<>();
        jdbc.sql("""
                        select distinct on (e.error_type) e.error_type, e.excerpt, e.correction, e.explanation
                        from attempt_error e join practice_attempt a on a.id = e.attempt_id
                        where a.created_at >= :since and (:dir = '' or a.direction = :dir)
                        order by e.error_type, a.created_at desc, e.id desc
                        """)
                .param("since", Timestamp.from(since))
                .param("dir", dir)
                .query((rs, n) -> {
                    latest.put(ErrorType.valueOf(rs.getString("error_type")), new ErrorExample(
                            rs.getString("excerpt"), rs.getString("correction"), rs.getString("explanation")));
                    return null;
                })
                .list();

        return jdbc.sql("""
                        select e.error_type, count(*) as total
                        from attempt_error e join practice_attempt a on a.id = e.attempt_id
                        where a.created_at >= :since and (:dir = '' or a.direction = :dir)
                        group by e.error_type
                        order by total desc, e.error_type
                        """)
                .param("since", Timestamp.from(since))
                .param("dir", dir)
                .query((rs, n) -> {
                    ErrorType type = ErrorType.valueOf(rs.getString("error_type"));
                    return new ErrorStat(type, type.getLabel(), rs.getLong("total"), latest.get(type));
                })
                .list();
    }

    private static BigDecimal round(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }
}
