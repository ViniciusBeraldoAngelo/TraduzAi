package br.com.traduzai.stats;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.traduzai.practice.TranslationDirection;
import br.com.traduzai.stats.StatsDtos.StatsSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/stats")
@Tag(name = "Estatísticas", description = "Meta do dia, sequência de dias e evolução")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/summary")
    @Operation(summary = "Resumo do painel: meta, sequência, série diária e erros mais frequentes")
    public StatsSummary summary(@RequestParam(defaultValue = "30") int days,
                                @RequestParam(required = false) TranslationDirection direction) {
        return statsService.summary(days, direction);
    }
}
