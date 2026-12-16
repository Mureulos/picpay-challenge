package com.picpaysimplificado.exceptions;

public class MerchantTransactionException extends RuntimeException {
    public MerchantTransactionException() {
        super("Merchants are not allowed to make transactions.");
    }
}
