CREATE SEQUENCE conta_numero_seq START WITH 1000001;

CREATE TABLE conta (
    id BIGSERIAL PRIMARY KEY,
    numero BIGINT NOT NULL,
    saldo NUMERIC(19, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    data_abertura TIMESTAMP WITH TIME ZONE NOT NULL,
    cliente_id BIGINT NOT NULL,
    CONSTRAINT uk_conta_numero UNIQUE (numero),
    CONSTRAINT uk_conta_cliente UNIQUE (cliente_id),
    CONSTRAINT fk_conta_cliente FOREIGN KEY (cliente_id) REFERENCES cliente (id),
    CONSTRAINT ck_conta_saldo_nao_negativo CHECK (saldo >= 0),
    CONSTRAINT ck_conta_status CHECK (status IN ('ATIVA'))
);
