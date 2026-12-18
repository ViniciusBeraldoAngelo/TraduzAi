package br.com.traduzai.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Artigo colado pelo usuário. O link é opcional, mas evita duplicatas quando informado. */
public record ManualArticleRequest(
        @NotBlank(message = "informe o título") @Size(max = 500, message = "máximo de 500 caracteres") String title,
        @Size(max = 300, message = "máximo de 300 caracteres") String author,
        @Size(max = 1000, message = "máximo de 1000 caracteres") String url,
        @NotNull(message = "informe o tema") Long topicId,
        @NotBlank(message = "cole o texto do artigo") @Size(max = 50_000, message = "máximo de 50 mil caracteres") String text) {
}
