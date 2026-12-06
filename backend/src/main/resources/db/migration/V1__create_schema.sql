-- Esquema do Checkeys (docs/modelagem-chave-principal-reserva.md, seção 3).
CREATE TABLE sala (
    id VARCHAR(10) PRIMARY KEY,
    nome VARCHAR(60) NOT NULL,
    ativa BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE reserva (
    id VARCHAR(36) PRIMARY KEY,
    sala_id VARCHAR(10) NOT NULL REFERENCES sala(id),
    titular VARCHAR(100) NOT NULL,
    matricula VARCHAR(20) NOT NULL,
    email_titular VARCHAR(120) NOT NULL,
    inicio TIMESTAMPTZ NOT NULL,
    fim TIMESTAMPTZ NOT NULL,
    recorrencia VARCHAR(30) NOT NULL DEFAULT 'Única',
    status VARCHAR(15) NOT NULL CHECK (status IN ('CONFIRMADA', 'CANCELADA')),
    origem VARCHAR(15) NOT NULL DEFAULT 'EXEMPLO' CHECK (origem IN ('EXEMPLO', 'MANUAL', 'INTEGRACAO'))
);

CREATE TABLE chave (
    id VARCHAR(10) PRIMARY KEY,
    sala_id VARCHAR(10) NOT NULL REFERENCES sala(id),
    tipo VARCHAR(15) NOT NULL CHECK (tipo IN ('PRINCIPAL', 'RESERVA')),
    codigo VARCHAR(20) NOT NULL UNIQUE,
    nfc_uid VARCHAR(64) UNIQUE,
    status VARCHAR(15) NOT NULL DEFAULT 'DISPONIVEL' CHECK (status IN ('DISPONIVEL', 'EM_USO', 'EXTRAVIADA')),
    reserva_atual_id VARCHAR(36) REFERENCES reserva(id),
    retirada_em TIMESTAMPTZ,
    operador_retirada VARCHAR(60),
    aviso_atraso_enviado_em TIMESTAMPTZ,
    CONSTRAINT uq_chave_sala_tipo UNIQUE (sala_id, tipo)
);

CREATE TABLE movimentacao (
    id VARCHAR(36) PRIMARY KEY,
    chave_id VARCHAR(10) REFERENCES chave(id),
    sala_id VARCHAR(10) REFERENCES sala(id),
    reserva_id VARCHAR(36) REFERENCES reserva(id),
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('RETIRADA', 'DEVOLUCAO', 'NEGADA', 'BLOQUEADA', 'DESCONHECIDA', 'AVISO_ATRASO')),
    metodo VARCHAR(15) NOT NULL CHECK (metodo IN ('QR', 'NFC', 'MANUAL', 'SIMULADO', 'SEM_LEITURA', 'SISTEMA')),
    operador VARCHAR(60) NOT NULL,
    titular VARCHAR(100),
    matricula VARCHAR(20),
    atraso_min INTEGER,
    codigo_lido VARCHAR(60),
    detalhe TEXT,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_chave_sala ON chave(sala_id);
CREATE INDEX idx_reserva_sala_horario ON reserva(sala_id, status, inicio, fim);
CREATE INDEX idx_movimentacao_criado_em ON movimentacao(criado_em DESC);
