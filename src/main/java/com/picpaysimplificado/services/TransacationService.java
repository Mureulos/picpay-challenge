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
        Wallet sender;
        Wallet receiver;

        if (transaction.sender() < transaction.receiver()) {
            sender = this.walletService.findWalletByIdForUpdate(transaction.sender());
            receiver = this.walletService.findWalletByIdForUpdate(transaction.receiver());
        } else {
            receiver = this.walletService.findWalletByIdForUpdate(transaction.receiver());
            sender = this.walletService.findWalletByIdForUpdate(transaction.sender());
        }

        this.walletService.validateTransaction(sender, transaction.value());

        boolean isAuthorized = this.authorizeTransaction(sender, transaction.value());

        if (!isAuthorized) {
            throw new UnauthorizedTransactionException();
        }

        Transaction newTransaction = new Transaction();
        newTransaction.setAmount(transaction.value());
        newTransaction.setSender(sender);
        newTransaction.setReceiver(receiver);
        newTransaction.setTimestamp(LocalDateTime.now());

        sender.setBalance(sender.getBalance().subtract(transaction.value()));
        receiver.setBalance(receiver.getBalance().add(transaction.value()));

        this.repository.save(newTransaction);
        this.walletService.saveWallet(sender);
        this.walletService.saveWallet(receiver);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                notificationProducer.sendNotification(sender, "Transaction created successfully");
                notificationProducer.sendNotification(receiver, "You received a new transaction");
            }
        });

        return newTransaction;
    }

    public boolean authorizeTransaction(Wallet sender, BigDecimal value) {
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