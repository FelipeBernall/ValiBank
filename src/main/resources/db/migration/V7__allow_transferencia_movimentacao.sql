ALTER TABLE movimentacao
    DROP CONSTRAINT ck_movimentacao_tipo;

ALTER TABLE movimentacao
    ALTER COLUMN tipo TYPE VARCHAR(30);

ALTER TABLE movimentacao
    ADD CONSTRAINT ck_movimentacao_tipo CHECK (tipo IN ('DEPOSITO', 'SAQUE', 'TRANSFERENCIA_ENTRADA', 'TRANSFERENCIA_SAIDA'));
