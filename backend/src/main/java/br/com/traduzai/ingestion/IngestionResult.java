package br.com.traduzai.ingestion;

/** Resultado da busca de uma fonte. */
public record IngestionResult(
        Long sourceId,
        String sourceName,
        boolean success,
        int itemsFound,
        int articlesCreated,
        String error) {

    static IngestionResult success(Long sourceId, String sourceName, int itemsFound, int articlesCreated) {
        return new IngestionResult(sourceId, sourceName, true, itemsFound, articlesCreated, null);
    }

    static IngestionResult failure(Long sourceId, String sourceName, String error) {
        return new IngestionResult(sourceId, sourceName, false, 0, 0, error);
    }
}
