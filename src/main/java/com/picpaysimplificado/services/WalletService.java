package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.wallet.Wallet;
import com.picpaysimplificado.domain.wallet.WalletType;
import com.picpaysimplificado.dtos.WalletDTO;
import com.picpaysimplificado.exceptions.InsufficientBalanceException;
import com.picpaysimplificado.exceptions.MerchantTransactionException;
import com.picpaysimplificado.exceptions.WalletNotFoundException;
import com.picpaysimplificado.repositories.WalletRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class WalletService {
    @Autowired
    private WalletRepository repository;

    public void validateTransaction(Wallet sender, BigDecimal amount)
    {
        if (sender.getWalletType() == WalletType.MERCHANT)
        {
            throw new MerchantTransactionException();
        }

        if (sender.getBalance().compareTo(amount) < 0)
        {
            throw new InsufficientBalanceException();
        }
    }

    public Wallet findWalletById(Long id) {
        return this.repository.findWalletById(id).orElseThrow(() -> new WalletNotFoundException(id));
    }

    public Wallet findWalletByIdForUpdate(Long id) {
        return this.repository.findWalletByIdForUpdate(id).orElseThrow(() -> new WalletNotFoundException(id));
    }

    public void saveWallet(Wallet wallet) {
        this.repository.save(wallet);
    }

    public Wallet createWallet(WalletDTO data) {
        Wallet newWallet = new Wallet(data);
        this.saveWallet(newWallet);

        return newWallet;
    }

    public List<Wallet> getAllWallets() {
        return this.repository.findAll();
    }
}
