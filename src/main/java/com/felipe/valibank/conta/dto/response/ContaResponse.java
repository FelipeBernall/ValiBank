package com.felipe.valibank.conta.dto.response;

import com.felipe.valibank.conta.entity.StatusConta;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ContaResponse(
        Long id,
        Long numero,
        BigDecimal saldo,
        StatusConta status,
        OffsetDateTime dataAbertura,
        Long clienteId
) {
}
