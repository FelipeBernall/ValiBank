package com.felipe.valibank.cliente.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CpfValidoValidatorTest {

    private final CpfValidoValidator validator = new CpfValidoValidator();

    @Test
    void deveAceitarCpfValidoComPontuacao() {
        assertThat(validator.isValid("529.982.247-25", null)).isTrue();
    }

    @Test
    void deveRejeitarCpfComDigitosRepetidos() {
        assertThat(validator.isValid("111.111.111-11", null)).isFalse();
    }

    @Test
    void deveRejeitarCpfComDigitoVerificadorInvalido() {
        assertThat(validator.isValid("529.982.247-24", null)).isFalse();
    }
}
