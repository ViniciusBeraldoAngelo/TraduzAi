package br.com.traduzai.topic;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

/** Temas que devem ficar selecionados. Os que não estiverem na lista são desmarcados. */
public record TopicSelectionRequest(@NotNull(message = "informe a lista de temas") Set<Long> topicIds) {
}
