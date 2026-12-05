package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Como a chave foi identificada no balcão. No JSON vai em minúsculas, como no front-end. */
public enum Metodo {
    QR, NFC, MANUAL, SIMULADO, SEM_LEITURA, SISTEMA;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static Metodo of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
