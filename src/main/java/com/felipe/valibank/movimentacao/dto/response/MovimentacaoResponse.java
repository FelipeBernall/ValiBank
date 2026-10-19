package com.felipe.valibank.movimentacao.dto.response;

import com.felipe.valibank.movimentacao.entity.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record MovimentacaoResponse(
        TipoMovimentacao tipo,
        BigDecimal valor,
        OffsetDateTime dataMovimentacao,
        UUID transferenciaId,
        Long contaOrigemId,
        Long contaDestinoId
) {
}
