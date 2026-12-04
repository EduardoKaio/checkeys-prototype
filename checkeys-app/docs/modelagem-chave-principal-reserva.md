# Modelagem: Chave Principal e Chave Reserva — Checkeys (SEPA)

> **Cartão Trello:** `[Allyson] Modelar a regra de chave principal e chave reserva`  
> **Responsável:** Allyson · **Requisitos relacionados:** `RF01`, `RF02`, `RF09`, `RN06`, `D05`

## 1. Decisões de Regra de Negócio (`RN06`)

- **Prioridade da chave principal:** enquanto a chave principal estiver disponível na bancada, a chave reserva não pode ser retirada — a recepção entrega sempre a principal.
- **Liberação da chave reserva (exceção controlada):** a chave reserva só pode ser retirada quando a chave principal estiver indisponível (atrasada de reserva já encerrada ou extraviada) e existir reserva confirmada ativa para a sala.
- **Limite de simultaneidade:** para uma mesma reserva ativa, apenas **uma** chave pode estar retirada. As duas chaves da mesma sala só podem estar fora ao mesmo tempo nesse cenário de exceção (principal atrasada + reserva ativa vigente).
- **Exibição no Painel:** mantém **1 card por sala (17 cards)**, indicando com destaque qual chave está na bancada, em uso ou atrasada (`Principal` / `Reserva`).

## 2. Diagrama ER Atualizado (PostgreSQL / Spring Boot)

```mermaid
erDiagram
    SALA ||--o{ CHAVE : possui
    SALA ||--o{ RESERVA : recebe
    RESERVA ||--o| CHAVE : "posse atual"
    CHAVE ||--o{ MOVIMENTACAO : registra
    SALA ||--o{ MOVIMENTACAO : refere_se
    RESERVA ||--o{ MOVIMENTACAO : origina

    SALA {
        varchar id PK "s01..s17"
        varchar nome "Sala 01..17"
        boolean ativa "default true"
    }

    CHAVE {
        varchar id PK "k01, k01r..."
        varchar sala_id FK
        varchar tipo "PRINCIPAL | RESERVA"
        varchar codigo UK "CHK-XXXXXX"
        varchar nfc_uid UK "nullable"
        varchar status "DISPONIVEL | EM_USO | EXTRAVIADA"
        varchar reserva_atual_id FK "nullable"
        timestamptz retirada_em "nullable"
        varchar operador_retirada "nullable"
        timestamptz aviso_atraso_enviado_em "nullable"
    }

    RESERVA {
        varchar id PK "UUID"
        varchar sala_id FK
        varchar titular
        varchar matricula
        varchar email_titular "aviso de atraso"
        timestamptz inicio
        timestamptz fim
        varchar recorrencia
        varchar status "CONFIRMADA | CANCELADA"
        varchar origem "EXEMPLO | MANUAL | INTEGRACAO"
    }

    MOVIMENTACAO {
        varchar id PK "UUID"
        varchar chave_id FK "nullable"
        varchar sala_id FK "nullable"
        varchar reserva_id FK "nullable"
        varchar tipo "RETIRADA | DEVOLUCAO | NEGADA | BLOQUEADA | DESCONHECIDA | AVISO_ATRASO"
        varchar metodo "QR | NFC | MANUAL | SIMULADO | SEM_LEITURA | SISTEMA"
        varchar operador
        varchar titular "nullable"
        varchar matricula "nullable"
        integer atraso_min "nullable"
        varchar codigo_lido "nullable"
        text detalhe "nullable"
        timestamptz criado_em
    }
```

## 3. DDL PostgreSQL (Sugestão Flyway `V1__create_schema.sql`)

```sql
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
```

## 4. Lista das 34 Chaves para o Seed (`V2__seed_salas_chaves.sql`)

| Sala | ID Principal | Código Principal | ID Reserva | Código Reserva |
| :--- | :--- | :--- | :--- | :--- |
| Sala 01 (`s01`) | `k01` | `CHK-7F3A9C` | `k01r` | `CHK-4A9E12` |
| Sala 02 (`s02`) | `k02` | `CHK-2B81D4` | `k02r` | `CHK-8C3F60` |
| Sala 03 (`s03`) | `k03` | `CHK-C40E57` | `k03r` | `CHK-1D7B29` |
| Sala 04 (`s04`) | `k04` | `CHK-91AF26` | `k04r` | `CHK-E50A84` |
| Sala 05 (`s05`) | `k05` | `CHK-5D0B38` | `k05r` | `CHK-6F21C7` |
| Sala 06 (`s06`) | `k06` | `CHK-E62C71` | `k06r` | `CHK-9B4E03` |
| Sala 07 (`s07`) | `k07` | `CHK-38F4A0` | `k07r` | `CHK-2E8C51` |
| Sala 08 (`s08`) | `k08` | `CHK-A7193E` | `k08r` | `CHK-D16A98` |
| Sala 09 (`s09`) | `k09` | `CHK-4C5D82` | `k09r` | `CHK-70F3B6` |
| Sala 10 (`s10`) | `k10` | `CHK-F02B69` | `k10r` | `CHK-3C59E2` |
| Sala 11 (`s11`) | `k11` | `CHK-1E8A47` | `k11r` | `CHK-A82D4F` |
| Sala 12 (`s12`) | `k12` | `CHK-B39C05` | `k12r` | `CHK-54E710` |
| Sala 13 (`s13`) | `k13` | `CHK-6A47E1` | `k13r` | `CHK-C91B6A` |
| Sala 14 (`s14`) | `k14` | `CHK-D85F13` | `k14r` | `CHK-0F64D8` |
| Sala 15 (`s15`) | `k15` | `CHK-0C92BA` | `k15r` | `CHK-83A2F5` |
| Sala 16 (`s16`) | `k16` | `CHK-8E16D7` | `k16r` | `CHK-B70C3E` |
| Sala 17 (`s17`) | `k17` | `CHK-73BA4F` | `k17r` | `CHK-49D8A1` |

```sql
INSERT INTO sala (id, nome) VALUES
  ('s01', 'Sala 01'), ('s02', 'Sala 02'), ('s03', 'Sala 03'), ('s04', 'Sala 04'),
  ('s05', 'Sala 05'), ('s06', 'Sala 06'), ('s07', 'Sala 07'), ('s08', 'Sala 08'),
  ('s09', 'Sala 09'), ('s10', 'Sala 10'), ('s11', 'Sala 11'), ('s12', 'Sala 12'),
  ('s13', 'Sala 13'), ('s14', 'Sala 14'), ('s15', 'Sala 15'), ('s16', 'Sala 16'),
  ('s17', 'Sala 17');

INSERT INTO chave (id, sala_id, tipo, codigo, status) VALUES
  ('k01',  's01', 'PRINCIPAL', 'CHK-7F3A9C', 'DISPONIVEL'),
  ('k01r', 's01', 'RESERVA',   'CHK-4A9E12', 'DISPONIVEL'),
  ('k02',  's02', 'PRINCIPAL', 'CHK-2B81D4', 'DISPONIVEL'),
  ('k02r', 's02', 'RESERVA',   'CHK-8C3F60', 'DISPONIVEL'),
  ('k03',  's03', 'PRINCIPAL', 'CHK-C40E57', 'DISPONIVEL'),
  ('k03r', 's03', 'RESERVA',   'CHK-1D7B29', 'DISPONIVEL'),
  ('k04',  's04', 'PRINCIPAL', 'CHK-91AF26', 'DISPONIVEL'),
  ('k04r', 's04', 'RESERVA',   'CHK-E50A84', 'DISPONIVEL'),
  ('k05',  's05', 'PRINCIPAL', 'CHK-5D0B38', 'DISPONIVEL'),
  ('k05r', 's05', 'RESERVA',   'CHK-6F21C7', 'DISPONIVEL'),
  ('k06',  's06', 'PRINCIPAL', 'CHK-E62C71', 'DISPONIVEL'),
  ('k06r', 's06', 'RESERVA',   'CHK-9B4E03', 'DISPONIVEL'),
  ('k07',  's07', 'PRINCIPAL', 'CHK-38F4A0', 'DISPONIVEL'),
  ('k07r', 's07', 'RESERVA',   'CHK-2E8C51', 'DISPONIVEL'),
  ('k08',  's08', 'PRINCIPAL', 'CHK-A7193E', 'DISPONIVEL'),
  ('k08r', 's08', 'RESERVA',   'CHK-D16A98', 'DISPONIVEL'),
  ('k09',  's09', 'PRINCIPAL', 'CHK-4C5D82', 'DISPONIVEL'),
  ('k09r', 's09', 'RESERVA',   'CHK-70F3B6', 'DISPONIVEL'),
  ('k10',  's10', 'PRINCIPAL', 'CHK-F02B69', 'DISPONIVEL'),
  ('k10r', 's10', 'RESERVA',   'CHK-3C59E2', 'DISPONIVEL'),
  ('k11',  's11', 'PRINCIPAL', 'CHK-1E8A47', 'DISPONIVEL'),
  ('k11r', 's11', 'RESERVA',   'CHK-A82D4F', 'DISPONIVEL'),
  ('k12',  's12', 'PRINCIPAL', 'CHK-B39C05', 'DISPONIVEL'),
  ('k12r', 's12', 'RESERVA',   'CHK-54E710', 'DISPONIVEL'),
  ('k13',  's13', 'PRINCIPAL', 'CHK-6A47E1', 'DISPONIVEL'),
  ('k13r', 's13', 'RESERVA',   'CHK-C91B6A', 'DISPONIVEL'),
  ('k14',  's14', 'PRINCIPAL', 'CHK-D85F13', 'DISPONIVEL'),
  ('k14r', 's14', 'RESERVA',   'CHK-0F64D8', 'DISPONIVEL'),
  ('k15',  's15', 'PRINCIPAL', 'CHK-0C92BA', 'DISPONIVEL'),
  ('k15r', 's15', 'RESERVA',   'CHK-83A2F5', 'DISPONIVEL'),
  ('k16',  's16', 'PRINCIPAL', 'CHK-8E16D7', 'DISPONIVEL'),
  ('k16r', 's16', 'RESERVA',   'CHK-B70C3E', 'DISPONIVEL'),
  ('k17',  's17', 'PRINCIPAL', 'CHK-73BA4F', 'DISPONIVEL'),
  ('k17r', 's17', 'RESERVA',   'CHK-49D8A1', 'DISPONIVEL');
```
