package com.felipe.valibank.transferencia.dto.response;

import com.felipe.valibank.conta.dto.response.ContaResponse;

public record TransferenciaResponse(
        ContaResponse contaOrigem,
        ContaResponse contaDestino
) {
}
