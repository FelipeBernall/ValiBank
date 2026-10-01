package com.felipe.valibank.cliente.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import org.hibernate.validator.constraints.br.CPF;

import java.time.LocalDate;

public record ClienteRequest(
        @NotBlank(message = "nome é obrigatório")
        String nome,

        @NotBlank(message = "cpf é obrigatório")
        @CPF(message = "cpf deve ser válido")
        String cpf,

        @NotBlank(message = "e-mail é obrigatório")
        @Email(message = "e-mail deve ser válido")
        String email,

        @NotBlank(message = "telefone é obrigatório")
        @Pattern(regexp = "^[0-9+()\\s-]{8,20}$", message = "telefone deve ser válido")
        String telefone,

        @NotNull(message = "data de nascimento é obrigatória")
        @Past(message = "data de nascimento deve estar no passado")
        LocalDate dataNascimento
) {
}
