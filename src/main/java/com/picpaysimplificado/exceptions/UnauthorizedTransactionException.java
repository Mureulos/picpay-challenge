package com.picpaysimplificado.exceptions;

public class UnauthorizedTransactionException extends RuntimeException {
    public UnauthorizedTransactionException() {
        super("Transaction not authorized.");
    }
}
