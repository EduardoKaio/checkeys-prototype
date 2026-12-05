package br.ufrn.sepa.checkeys.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/** Situação física da chave. No JSON vai em minúsculas, como no front-end. */
public enum StatusChave {
    DISPONIVEL, EM_USO, EXTRAVIADA;

    @JsonValue
    public String json() {
        return name().toLowerCase();
    }

    @JsonCreator
    public static StatusChave of(String valor) {
        return valueOf(valor.trim().toUpperCase());
    }
}
