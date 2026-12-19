package br.com.traduzai.settings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSettingsRequest(
        @NotNull(message = "informe a meta diária")
        @Min(value = 1, message = "a meta mínima é 1 parágrafo")
        @Max(value = 30, message = "a meta máxima é 30 parágrafos") Integer dailyGoal) {
}
