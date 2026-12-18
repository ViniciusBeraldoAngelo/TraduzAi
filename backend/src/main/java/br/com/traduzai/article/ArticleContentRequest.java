package br.com.traduzai.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Texto completo colado para um artigo que só tinha o resumo. */
public record ArticleContentRequest(
        @NotBlank(message = "cole o texto do artigo") @Size(max = 50_000, message = "máximo de 50 mil caracteres") String text) {
}
