package com.picpaysimplificado.repositories;

import com.picpaysimplificado.domain.wallet.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet, Long> {
    Optional<Wallet> findWalletByDocument(String document);
    Optional<Wallet> findWalletById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM wallets u WHERE u.id = :id")
    Optional<Wallet> findWalletByIdForUpdate(Long id);
}
