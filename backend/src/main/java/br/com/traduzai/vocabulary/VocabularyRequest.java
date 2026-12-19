package br.com.traduzai.vocabulary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VocabularyRequest(
        @NotBlank(message = "informe a palavra ou expressão") @Size(max = 200, message = "máximo de 200 caracteres") String term,
        @NotBlank(message = "informe a tradução") @Size(max = 300, message = "máximo de 300 caracteres") String translation,
        @Size(max = 2000, message = "máximo de 2 mil caracteres") String exampleSentence,
        Long attemptId) {
}
