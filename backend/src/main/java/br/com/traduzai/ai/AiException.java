package br.com.traduzai.ai;

/** A IA não respondeu ou respondeu algo inválido. A mensagem é mostrada ao usuário. */
public class AiException extends RuntimeException {

    public AiException(String message) {
        super(message);
    }

    public AiException(String message, Throwable cause) {
        super(message, cause);
    }
}
