package com.picpaysimplificado.dtos;

import com.picpaysimplificado.domain.wallet.WalletType;

import java.math.BigDecimal;

public record WalletDTO (String firstName, String lastName, String document, BigDecimal balance, String email, String password, WalletType walletType) {
}
