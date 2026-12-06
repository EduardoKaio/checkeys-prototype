package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** De onde veio a reserva. No JSON vai em minúsculas, como no front-end. */
public enum OrigemReserva {
    EXEMPLO, MANUAL, INTEGRACAO;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static OrigemReserva of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
