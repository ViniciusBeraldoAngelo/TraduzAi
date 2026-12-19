package br.com.traduzai.common;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Define o que é "hoje" para a meta e a sequência de dias. O dia vira à
 * meia-noite do fuso configurado (traduzai.timezone), não à meia-noite UTC.
 */
@Component
public class PracticeCalendar {

    private final Clock clock;
    private final ZoneId zone;

    public PracticeCalendar(Clock clock, @Value("${traduzai.timezone:America/Sao_Paulo}") String timezone) {
        this.clock = clock;
        this.zone = ZoneId.of(timezone);
    }

    public ZoneId zone() {
        return zone;
    }

    public Instant now() {
        return clock.instant();
    }

    public LocalDate today() {
        return LocalDate.now(clock.withZone(zone));
    }

    public Instant startOf(LocalDate day) {
        return day.atStartOfDay(zone).toInstant();
    }
}
