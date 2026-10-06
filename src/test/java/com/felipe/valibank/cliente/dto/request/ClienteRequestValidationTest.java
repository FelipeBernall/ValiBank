package com.felipe.valibank.cliente.dto.request;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ClienteRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void deveAceitarCpfValidoComPontuacao() {
        ClienteRequest request = clienteComCpf("529.982.247-25");

        assertThat(validator.validate(request))
                .noneMatch(violacao -> violacao.getPropertyPath().toString().equals("cpf"));
    }

    @Test
    void deveRejeitarCpfInvalido() {
        ClienteRequest request = clienteComCpf("529.982.247-24");

        assertThat(validator.validate(request))
                .anyMatch(violacao -> violacao.getPropertyPath().toString().equals("cpf"));
    }

    private ClienteRequest clienteComCpf(String cpf) {
        return new ClienteRequest(
                "Maria Silva", cpf, "maria@email.com", "11999999999", LocalDate.of(1990, 1, 1)
        );
    }
}
