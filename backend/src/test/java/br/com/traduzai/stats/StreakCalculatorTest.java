package br.com.traduzai.stats;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.traduzai.stats.StreakCalculator.Streak;

class StreakCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

    @Test
    void semPraticaNenhumaASequenciaEZero() {
        assertThat(StreakCalculator.calculate(List.of(), TODAY)).isEqualTo(new Streak(0, 0, false));
    }

    @Test
    void contaHojeEOsDiasSeguidosAnteriores() {
        Streak streak = StreakCalculator.calculate(List.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2)), TODAY);
        assertThat(streak).isEqualTo(new Streak(3, 3, true));
    }

    @Test
    void hojeAindaNaoPraticadoNaoQuebraASequencia() {
        Streak streak = StreakCalculator.calculate(List.of(TODAY.minusDays(1), TODAY.minusDays(2)), TODAY);
        assertThat(streak).isEqualTo(new Streak(2, 2, false));
    }

    @Test
    void umDiaInteiroSemPraticarZeraASequencia() {
        Streak streak = StreakCalculator.calculate(List.of(TODAY.minusDays(2), TODAY.minusDays(3)), TODAY);
        assertThat(streak.current()).isZero();
        assertThat(streak.best()).isEqualTo(2);
    }

    @Test
    void guardaOMaiorRecordeMesmoQuandoAAtualEMenor() {
        List<LocalDate> days = List.of(
                TODAY.minusDays(10), TODAY.minusDays(9), TODAY.minusDays(8), TODAY.minusDays(7),
                TODAY.minusDays(1), TODAY);
        assertThat(StreakCalculator.calculate(days, TODAY)).isEqualTo(new Streak(2, 4, true));
    }

    @Test
    void diasRepetidosContamUmaVez() {
        Streak streak = StreakCalculator.calculate(List.of(TODAY, TODAY, TODAY.minusDays(1)), TODAY);
        assertThat(streak).isEqualTo(new Streak(2, 2, true));
    }
}
