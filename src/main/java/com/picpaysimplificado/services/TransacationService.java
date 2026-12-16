package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.transaction.Transaction;
import com.picpaysimplificado.domain.wallet.Wallet;
import com.picpaysimplificado.dtos.TransactionDTO;
import com.picpaysimplificado.exceptions.UnauthorizedTransactionException;
import com.picpaysimplificado.repositories.TransactionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Service
public class TransacationService {
    @Autowired
    private WalletService walletService;

    @Autowired
    private NotificationProducer notificationProducer;

    @Autowired
    private TransactionRepository repository;

    @Autowired
    private RestClient restClient;

    @Transactional
    public Transaction createTransaction(TransactionDTO transaction) {
        Wallet payer;
        Wallet payee;

        if (transaction.payer() < transaction.payee()) {
            payer = this.walletService.findWalletByIdForUpdate(transaction.payer());
            payee = this.walletService.findWalletByIdForUpdate(transaction.payee());
        } else {
            payee = this.walletService.findWalletByIdForUpdate(transaction.payee());
            payer = this.walletService.findWalletByIdForUpdate(transaction.payer());
        }

        this.walletService.validateTransaction(payer, transaction.value());

        boolean isAuthorized = this.authorizeTransaction(payer, transaction.value());

        if (!isAuthorized) {
            throw new UnauthorizedTransactionException();
        }

        Transaction newTransaction = new Transaction();
        newTransaction.setAmount(transaction.value());
        newTransaction.setPayer(payer);
        newTransaction.setPayee(payee);
        newTransaction.setTimestamp(LocalDateTime.now());

        payer.setBalance(payer.getBalance().subtract(transaction.value()));
        payee.setBalance(payee.getBalance().add(transaction.value()));

        this.repository.save(newTransaction);
        this.walletService.saveWallet(payer);
        this.walletService.saveWallet(payee);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificationProducer.sendNotification(payer, "Transaction created successfully");
                notificationProducer.sendNotification(payee, "You received a new transaction");
            }
        });

        return newTransaction;
    }

    public boolean authorizeTransaction(Wallet payer, BigDecimal value) {
        ResponseEntity<Map> response = restClient.get()
                .uri("https://util.devi.tools/api/v2/authorize")
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {})
                .toEntity(Map.class);

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            return false;
        }

        Object data = response.getBody().get("data");
        return data instanceof Map<?, ?> d && Boolean.TRUE.equals(d.get("authorization"));
    }
}