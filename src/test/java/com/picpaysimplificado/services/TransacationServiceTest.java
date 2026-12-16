package com.picpaysimplificado.services;

import com.picpaysimplificado.domain.user.User;
import com.picpaysimplificado.domain.user.UserType;
import com.picpaysimplificado.dtos.TransactionDTO;
import com.picpaysimplificado.dtos.UserDTO;
import com.picpaysimplificado.exceptions.InsufficientBalanceException;
import com.picpaysimplificado.exceptions.UnauthorizedTransactionException;
import com.picpaysimplificado.repositories.TransactionRepository;
import com.picpaysimplificado.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
class TransacationServiceTest {
    @Autowired
    private TransacationService transacationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @MockitoSpyBean
    private TransacationService transacationServiceSpy;

    @MockitoSpyBean
    private UserService userService;

    @MockitoBean
    private NotificationProducer notificationProducer;

    private User sender;
    private User receiver;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        userRepository.deleteAll();

        sender = userRepository.save(new User(new UserDTO("Ana", "Silva", "111", new BigDecimal("100"), "ana@email.com", "123", UserType.COMMON)));
        receiver = userRepository.save(new User(new UserDTO("Bruno", "Souza", "222", new BigDecimal("50"), "bruno@email.com", "123", UserType.COMMON)));

        doReturn(true).when(transacationServiceSpy).authorizeTransaction(any(), any());
    }

    @Test
    void shouldMoveBalanceAndNotifyAfterCommit() {
        transacationService.createTransaction(new TransactionDTO(new BigDecimal("30"), sender.getId(), receiver.getId()));

        assertThat(balanceOf(sender)).isEqualByComparingTo("70");
        assertThat(balanceOf(receiver)).isEqualByComparingTo("80");
        assertThat(transactionRepository.count()).isEqualTo(1);
        verify(notificationProducer, times(2)).sendNotification(any(), anyString());
    }

    @Test
    void shouldRollbackEverythingWhenSavingReceiverFails() {
        doThrow(new RuntimeException("database failure"))
                .when(userService).saveUser(argThat(user -> user.getId().equals(receiver.getId())));

        assertThatThrownBy(() -> transacationService.createTransaction(new TransactionDTO(new BigDecimal("30"), sender.getId(), receiver.getId())))
                .hasMessage("database failure");

        assertThat(balanceOf(sender)).isEqualByComparingTo("100");
        assertThat(balanceOf(receiver)).isEqualByComparingTo("50");
        assertThat(transactionRepository.count()).isZero();
        verify(notificationProducer, never()).sendNotification(any(), anyString());
    }

    @Test
    void shouldNotMoveBalanceWhenTransactionIsUnauthorized() {
        doReturn(false).when(transacationServiceSpy).authorizeTransaction(any(), any());

        assertThatThrownBy(() -> transacationService.createTransaction(new TransactionDTO(new BigDecimal("30"), sender.getId(), receiver.getId())))
                .isInstanceOf(UnauthorizedTransactionException.class);

        assertThat(balanceOf(sender)).isEqualByComparingTo("100");
        assertThat(balanceOf(receiver)).isEqualByComparingTo("50");
        assertThat(transactionRepository.count()).isZero();
        verify(notificationProducer, never()).sendNotification(any(), anyString());
    }

    @Test
    void shouldNotSpendTheSameBalanceTwiceWhenTransfersAreConcurrent() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> transfer = () -> {
            start.await();
            try {
                transacationService.createTransaction(new TransactionDTO(new BigDecimal("100"), sender.getId(), receiver.getId()));
                return true;
            } catch (InsufficientBalanceException exception) {
                return false;
            }
        };

        List<Future<Boolean>> results = new ArrayList<>();
        results.add(executor.submit(transfer));
        results.add(executor.submit(transfer));
        start.countDown();

        int successes = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) {
                successes++;
            }
        }
        executor.shutdown();

        assertThat(successes).isEqualTo(1);
        assertThat(balanceOf(sender)).isEqualByComparingTo("0");
        assertThat(balanceOf(receiver)).isEqualByComparingTo("150");
        assertThat(transactionRepository.count()).isEqualTo(1);
    }

    private BigDecimal balanceOf(User user) {
        return userRepository.findById(user.getId()).orElseThrow().getBalance();
    }
}
