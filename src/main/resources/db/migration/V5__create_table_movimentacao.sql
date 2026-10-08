ALTER TABLE conta
    DROP CONSTRAINT ck_conta_status;

ALTER TABLE conta
    ADD CONSTRAINT ck_conta_status CHECK (status IN ('ATIVA', 'INATIVA'));

CREATE TABLE movimentacao (
    id BIGSERIAL PRIMARY KEY,
    conta_id BIGINT NOT NULL,
    tipo VARCHAR(20) NOT NULL,
    valor NUMERIC(19, 2) NOT NULL,
    data_movimentacao TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_movimentacao_conta FOREIGN KEY (conta_id) REFERENCES conta (id),
    CONSTRAINT ck_movimentacao_tipo CHECK (tipo IN ('DEPOSITO')),
    CONSTRAINT ck_movimentacao_valor_positivo CHECK (valor > 0)
);
