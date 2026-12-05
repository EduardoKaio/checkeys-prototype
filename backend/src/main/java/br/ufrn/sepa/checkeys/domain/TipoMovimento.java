package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Tipo de registro no histórico. No JSON vai em minúsculas, como no front-end. */
public enum TipoMovimento {
    RETIRADA, DEVOLUCAO, NEGADA, BLOQUEADA, DESCONHECIDA, AVISO_ATRASO;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static TipoMovimento of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
