package com.felipe.valibank.transferencia.dto.response;

import com.felipe.valibank.conta.dto.response.ContaResponse;

import java.util.UUID;

public record TransferenciaResponse(
        UUID transferenciaId,
        ContaResponse contaOrigem,
        ContaResponse contaDestino
) {
}
