CREATE TABLE aviso_atraso (
    chave_id VARCHAR(10) NOT NULL REFERENCES chave(id),
    reserva_id VARCHAR(36) NOT NULL REFERENCES reserva(id),
    retirada_em TIMESTAMPTZ NOT NULL,
    enviado_em TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (chave_id, reserva_id, retirada_em)
);
