package com.felipe.valibank.conta.exception;

public class SaldoInsuficienteException extends RuntimeException {

    public SaldoInsuficienteException(Long id) {
        this(id, "saque");
    }

    public SaldoInsuficienteException(Long id, String operacao) {
        super("Saldo insuficiente para " + operacao + " na conta: " + id);
    }
}
