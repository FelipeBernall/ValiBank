package com.felipe.valibank.cliente.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidoValidator implements ConstraintValidator<CpfValido, String> {

    @Override
    public boolean isValid(String cpf, ConstraintValidatorContext context) {
        if (cpf == null || cpf.isBlank()) {
            return true;
        }

        String numeros = cpf.replaceAll("\\D", "");
        if (!numeros.matches("\\d{11}") || numeros.chars().distinct().count() == 1) {
            return false;
        }

        return calcularDigito(numeros, 9) == Character.getNumericValue(numeros.charAt(9))
                && calcularDigito(numeros, 10) == Character.getNumericValue(numeros.charAt(10));
    }

    private int calcularDigito(String cpf, int tamanhoBase) {
        int soma = 0;
        for (int indice = 0; indice < tamanhoBase; indice++) {
            soma += Character.getNumericValue(cpf.charAt(indice)) * (tamanhoBase + 1 - indice);
        }

        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }
}
