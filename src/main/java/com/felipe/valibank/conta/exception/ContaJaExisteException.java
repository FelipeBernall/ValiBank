package com.felipe.valibank.conta.exception;

public class ContaJaExisteException extends RuntimeException {

    public ContaJaExisteException() {
        super("O cliente já possui uma conta cadastrada");
    }
}
