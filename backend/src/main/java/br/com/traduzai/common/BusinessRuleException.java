package br.com.traduzai.common;

/** Requisição válida no formato, mas que quebra uma regra de negócio: vira HTTP 422. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
