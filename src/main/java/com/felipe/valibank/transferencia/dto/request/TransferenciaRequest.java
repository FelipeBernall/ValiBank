package com.felipe.valibank.transferencia.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransferenciaRequest(
        @NotNull(message = "contaOrigemId é obrigatório")
        Long contaOrigemId,

        @NotNull(message = "contaDestinoId é obrigatório")
        Long contaDestinoId,

        @NotNull(message = "valor é obrigatório")
        @DecimalMin(value = "0.00", inclusive = false, message = "valor deve ser maior que zero")
        @Digits(integer = 17, fraction = 2, message = "valor deve ter no máximo 17 dígitos inteiros e 2 decimais")
        BigDecimal valor
) {
}
