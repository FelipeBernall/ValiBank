package com.felipe.valibank.cliente.exception;

public class ClienteJaExisteException extends RuntimeException {

    public ClienteJaExisteException(String campo) {
        super("Já existe cliente cadastrado com este " + campo);
    }
}
