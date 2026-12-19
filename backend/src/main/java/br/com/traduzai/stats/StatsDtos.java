package br.com.traduzai.stats;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import br.com.traduzai.practice.ErrorType;
import br.com.traduzai.practice.PracticeDtos.DailyGoal;
import br.com.traduzai.practice.TranslationDirection;
import br.com.traduzai.stats.StreakCalculator.Streak;

/** Formatos da API de estatísticas. */
public final class StatsDtos {

    private StatsDtos() {
    }

    /** Um dia do período. averageScore é nulo nos dias sem prática. */
    public record DayStat(LocalDate date, long paragraphs, long attempts, BigDecimal averageScore) {
    }

    public record ErrorExample(String excerpt, String correction, String explanation) {
    }

    public record ErrorStat(ErrorType type, String label, long count, ErrorExample latest) {
    }

    public record PeriodTotals(long attempts, long paragraphs, BigDecimal averageScore, long practicedDays) {
    }

    public record StatsSummary(
            int days,
            TranslationDirection direction,
            DailyGoal today,
            Streak streak,
            PeriodTotals period,
            long vocabularyCount,
            List<DayStat> daily,
            List<ErrorStat> errors) {
    }
}
