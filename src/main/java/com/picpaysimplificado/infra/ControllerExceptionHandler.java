package com.picpaysimplificado.infra;

import com.picpaysimplificado.dtos.ExceptionDTO;
import com.picpaysimplificado.exceptions.InsufficientBalanceException;
import com.picpaysimplificado.exceptions.MerchantTransactionException;
import com.picpaysimplificado.exceptions.NotificationServiceException;
import com.picpaysimplificado.exceptions.UnauthorizedTransactionException;
import com.picpaysimplificado.exceptions.WalletNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ControllerExceptionHandler {

    @ExceptionHandler(WalletNotFoundException.class)
    public ResponseEntity<ExceptionDTO> handleWalletNotFound(WalletNotFoundException exception) {
        return buildResponse(exception.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(MerchantTransactionException.class)
    public ResponseEntity<ExceptionDTO> handleMerchantTransaction(MerchantTransactionException exception) {
        return buildResponse(exception.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(UnauthorizedTransactionException.class)
    public ResponseEntity<ExceptionDTO> handleUnauthorizedTransaction(UnauthorizedTransactionException exception) {
        return buildResponse(exception.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(InsufficientBalanceException.class)
    public ResponseEntity<ExceptionDTO> handleInsufficientBalance(InsufficientBalanceException exception) {
        return buildResponse(exception.getMessage(), HttpStatus.UNPROCESSABLE_CONTENT);
    }

    @ExceptionHandler(NotificationServiceException.class)
    public ResponseEntity<ExceptionDTO> handleNotificationService(NotificationServiceException exception) {
        return buildResponse(exception.getMessage(), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ExceptionDTO> handleDuplicateEntry(DataIntegrityViolationException exception) {
        return buildResponse("Wallet already registered.", HttpStatus.CONFLICT);
    }

    private ResponseEntity<ExceptionDTO> buildResponse(String message, HttpStatus status) {
        return ResponseEntity.status(status).body(new ExceptionDTO(message, status.value()));
    }
}
