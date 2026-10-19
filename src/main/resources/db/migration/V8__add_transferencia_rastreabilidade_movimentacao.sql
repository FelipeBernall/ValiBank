ALTER TABLE movimentacao
    ADD COLUMN transferencia_id UUID,
    ADD COLUMN conta_origem_id BIGINT,
    ADD COLUMN conta_destino_id BIGINT;

WITH saidas AS (
    SELECT id,
           conta_id,
           valor,
           data_movimentacao,
           ROW_NUMBER() OVER (PARTITION BY valor, data_movimentacao ORDER BY id) AS sequencia
    FROM movimentacao
    WHERE tipo = 'TRANSFERENCIA_SAIDA'
), entradas AS (
    SELECT id,
           conta_id,
           valor,
           data_movimentacao,
           ROW_NUMBER() OVER (PARTITION BY valor, data_movimentacao ORDER BY id) AS sequencia
    FROM movimentacao
    WHERE tipo = 'TRANSFERENCIA_ENTRADA'
), transferencias_legadas AS (
    SELECT saidas.id AS saida_id,
           entradas.id AS entrada_id,
           saidas.conta_id AS conta_origem_id,
           entradas.conta_id AS conta_destino_id,
           md5('transferencia-' || saidas.id || '-' || entradas.id)::UUID AS transferencia_id
    FROM saidas
    JOIN entradas
      ON entradas.valor = saidas.valor
     AND entradas.data_movimentacao = saidas.data_movimentacao
     AND entradas.sequencia = saidas.sequencia
)
UPDATE movimentacao
SET transferencia_id = transferencias_legadas.transferencia_id,
    conta_origem_id = transferencias_legadas.conta_origem_id,
    conta_destino_id = transferencias_legadas.conta_destino_id
FROM transferencias_legadas
WHERE movimentacao.id IN (transferencias_legadas.saida_id, transferencias_legadas.entrada_id);

ALTER TABLE movimentacao
    ADD CONSTRAINT fk_movimentacao_conta_origem FOREIGN KEY (conta_origem_id) REFERENCES conta (id),
    ADD CONSTRAINT fk_movimentacao_conta_destino FOREIGN KEY (conta_destino_id) REFERENCES conta (id),
    ADD CONSTRAINT ck_movimentacao_rastreabilidade_transferencia CHECK (
        (tipo IN ('TRANSFERENCIA_ENTRADA', 'TRANSFERENCIA_SAIDA')
            AND transferencia_id IS NOT NULL
            AND conta_origem_id IS NOT NULL
            AND conta_destino_id IS NOT NULL
            AND conta_origem_id <> conta_destino_id)
        OR
        (tipo IN ('DEPOSITO', 'SAQUE')
            AND transferencia_id IS NULL
            AND conta_origem_id IS NULL
            AND conta_destino_id IS NULL)
    );

CREATE INDEX idx_movimentacao_transferencia_id ON movimentacao (transferencia_id);
