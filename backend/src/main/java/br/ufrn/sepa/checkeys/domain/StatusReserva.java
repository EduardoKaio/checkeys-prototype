package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Situação da reserva no Módulo de Reservas (simulado). No JSON vai em minúsculas, como no front-end. */
public enum StatusReserva {
    CONFIRMADA, CANCELADA;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static StatusReserva of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
