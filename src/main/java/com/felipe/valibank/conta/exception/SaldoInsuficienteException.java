package com.felipe.valibank.conta.exception;

public class SaldoInsuficienteException extends RuntimeException {

    public SaldoInsuficienteException(Long id) {
        super("Saldo insuficiente para saque na conta: " + id);
    }
}
