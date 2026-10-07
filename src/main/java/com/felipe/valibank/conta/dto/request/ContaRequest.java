package com.felipe.valibank.conta.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ContaRequest(
        @NotNull(message = "clienteId é obrigatório")
        @Positive(message = "clienteId deve ser positivo")
        Long clienteId
) {
}
