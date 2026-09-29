package com.felipe.valibank.cliente.dto.response;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ClienteResponse(
        Long id,
        String nome,
        String cpf,
        String email,
        String telefone,
        LocalDate dataNascimento,
        OffsetDateTime dataCadastro
) {
}
