package br.com.traduzai.source;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** Atualização parcial: só os campos não nulos são alterados. O tipo da fonte não muda. */
public record UpdateSourceRequest(
        @Size(min = 1, max = 120) String name,
        @Size(max = 500) String endpoint,
        @Size(max = 100) String externalSection,
        Long topicId,
        Boolean active,
        @Min(15) Integer fetchIntervalMin) {
}
