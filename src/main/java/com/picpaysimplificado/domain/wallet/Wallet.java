package com.picpaysimplificado.domain.wallet;

import com.picpaysimplificado.dtos.WalletDTO;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity(name="wallets")
@Table(name="wallets")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of="id")
public class Wallet {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;

    @Column(unique = true)
    private String document;

    @Column(unique = true)
    private String email;

    private String password;
    private BigDecimal balance;

    @Enumerated(EnumType.STRING)
    private WalletType walletType;

    public Wallet(WalletDTO data) {
        this.setFirstName(data.firstName());
        this.setLastName(data.lastName());
        this.setDocument(data.document());
        this.setBalance(data.balance());
        this.setEmail(data.email());
        this.setPassword(data.password());
        this.setWalletType(data.walletType());
    }
}
