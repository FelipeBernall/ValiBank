package com.felipe.valibank.transferencia.exception;

public class TransferenciaParaMesmaContaException extends RuntimeException {

    public TransferenciaParaMesmaContaException(Long contaId) {
        super("A conta de origem e destino devem ser diferentes: " + contaId);
    }
}
