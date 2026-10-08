package com.felipe.valibank.conta.exception;

public class ContaInativaException extends RuntimeException {

    public ContaInativaException(Long id) {
        super("Conta inativa: " + id);
    }
}
