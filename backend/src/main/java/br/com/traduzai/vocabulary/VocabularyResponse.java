package br.com.traduzai.vocabulary;

import java.time.Instant;

public record VocabularyResponse(Long id, String term, String translation, String exampleSentence, Instant createdAt) {

    static VocabularyResponse from(VocabularyItem item) {
        return new VocabularyResponse(item.getId(), item.getTerm(), item.getTranslation(),
                item.getExampleSentence(), item.getCreatedAt());
    }
}
