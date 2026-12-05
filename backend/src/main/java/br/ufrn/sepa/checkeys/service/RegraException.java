package br.ufrn.sepa.checkeys.service;

import org.springframework.http.HttpStatus;

/**
 * Pedido recusado por uma regra de negócio. Vira uma resposta {@code ProblemDetail} com o {@code codigo}
 * para o front-end saber qual tela mostrar e a mensagem para o operador.
 */
public class RegraException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public RegraException(HttpStatus status, String codigo, String mensagem) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
    }

    public static RegraException naoEncontrada(String oQue) {
        return new RegraException(HttpStatus.NOT_FOUND, "nao_encontrada", oQue + " não encontrada.");
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCodigo() {
        return codigo;
    }
}
