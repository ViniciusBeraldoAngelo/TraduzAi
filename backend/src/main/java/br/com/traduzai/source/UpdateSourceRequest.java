package br.com.traduzai.source;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Atualização parcial: só os campos não nulos são alterados. O tipo da fonte não muda. */
public record UpdateSourceRequest(
        @Size(min = 1, max = 120, message = "o nome deve ter de 1 a 120 caracteres") String name,
        @Size(max = 500, message = "máximo de 500 caracteres") String endpoint,
        @Size(max = 100, message = "máximo de 100 caracteres") String externalSection,
        Long topicId,
        Boolean active,
        @Min(value = 15, message = "o intervalo mínimo é de 15 minutos") Integer fetchIntervalMin) {
}
