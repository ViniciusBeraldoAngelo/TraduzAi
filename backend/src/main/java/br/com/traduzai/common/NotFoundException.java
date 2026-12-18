package br.com.traduzai.common;

/** Recurso não encontrado: vira HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " não encontrado(a)");
    }
}
