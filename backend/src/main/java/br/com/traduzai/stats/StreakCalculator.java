package br.com.traduzai.stats;

import java.time.LocalDate;
import java.util.Collection;
import java.util.TreeSet;

/**
 * Sequência de dias praticados. Um dia conta quando há pelo menos uma tradução
 * corrigida. Um dia inteiro sem praticar zera a sequência; o dia de hoje ainda
 * não quebra nada enquanto não termina.
 */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    public record Streak(int current, int best, boolean practicedToday) {
    }

    public static Streak calculate(Collection<LocalDate> practicedDays, LocalDate today) {
        TreeSet<LocalDate> days = new TreeSet<>(practicedDays);
        boolean practicedToday = days.contains(today);

        LocalDate cursor = practicedToday ? today : today.minusDays(1);
        int current = 0;
        while (days.contains(cursor)) {
            current++;
            cursor = cursor.minusDays(1);
        }

        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = day;
        }
        return new Streak(current, Math.max(best, current), practicedToday);
    }
}
