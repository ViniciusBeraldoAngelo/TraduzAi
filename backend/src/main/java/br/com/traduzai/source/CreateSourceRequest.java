package br.com.traduzai.source;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro de uma nova fonte. O serviço exige, para RSS, endpoint http(s) e topicId. */
public record CreateSourceRequest(
        @NotBlank(message = "informe o nome") @Size(max = 120, message = "máximo de 120 caracteres") String name,
        @NotNull(message = "informe o tipo") SourceType type,
        @Size(max = 500, message = "máximo de 500 caracteres") String endpoint,
        Long topicId,
        @Min(value = 15, message = "o intervalo mínimo é de 15 minutos") Integer fetchIntervalMin) {
}
