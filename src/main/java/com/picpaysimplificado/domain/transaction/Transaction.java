package com.picpaysimplificado.domain.transaction;

import com.picpaysimplificado.domain.wallet.Wallet;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity(name="transactions")
@Table(name="transactions")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(of="id")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private BigDecimal amount;

    @ManyToOne
    @JoinColumn(name = "payer_id", referencedColumnName = "id")
    private Wallet payer;

    @ManyToOne
    @JoinColumn(name = "payee_id", referencedColumnName = "id")
    private Wallet payee;

    private LocalDateTime timestamp;
}
