package com.felipe.valibank.exception;

import java.time.OffsetDateTime;
import java.util.List;

public record ApiErrorResponse(
        OffsetDateTime timestamp,
        int status,
        String mensagem,
        List<String> erros
) {
}
