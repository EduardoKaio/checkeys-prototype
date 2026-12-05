package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Chave principal ou chave reserva da sala (RN06). No JSON vai em minúsculas, como no front-end. */
public enum TipoChave {
    PRINCIPAL, RESERVA;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static TipoChave of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
