package br.com.traduzai.ingestion;

/** Falha ao baixar ou interpretar um feed. A mensagem é mostrada ao usuário. */
public class FeedFetchException extends RuntimeException {

    public FeedFetchException(String message) {
        super(message);
    }

    public FeedFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}
