ALTER TABLE movimentacao
    DROP CONSTRAINT ck_movimentacao_tipo;

ALTER TABLE movimentacao
    ADD CONSTRAINT ck_movimentacao_tipo CHECK (tipo IN ('DEPOSITO', 'SAQUE'));
