package br.com.traduzai.source;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cadastro de uma nova fonte. Regras por tipo (validadas no serviço):
 * RSS exige endpoint; GUARDIAN exige externalSection; ambos exigem topicId.
 */
public record CreateSourceRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull SourceType type,
        @Size(max = 500) String endpoint,
        @Size(max = 100) String externalSection,
        Long topicId,
        @Min(15) Integer fetchIntervalMin) {
}
