package org.example.services;

import org.example.dto.requests.CardPayment;
import org.example.dto.requests.DepositRequest;
import org.example.dto.requests.TransferRequest;
import org.example.dto.requests.WithdrawRequest;
import org.example.dto.responses.TransactionResponse;
import org.example.entities.Account;
import org.example.entities.AuditLogs;
import org.example.entities.FinancialLedger;
import org.example.entities.Transaction;
import org.example.enums.AttemptResult;
import org.example.enums.FailureReason;
import org.example.enums.TransactionStatus;
import org.example.enums.TransactionType;
import org.example.exceptions.*;
import org.example.repositories.*;
import org.example.testdata.AccountTestData;
import org.example.testdata.TransactionTestData;
import org.example.utility.RecipientIdentifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private AccountRepository accountRep;

    @Mock
    private AccountCredentialsRepository credentialsRep;

    @Mock
    private TransactionRepository transactionRep;

    @Mock
    private AuditLogsRepository logRepository;

    @Mock
    private LedgerRepository ledgerRep;

    @Mock
    private RecipientIdentifier identifier;

    @InjectMocks
    private TransactionService txService;

    @Test
    void deposit() {
        // 1. Arrange
        DepositRequest request = TransactionTestData.validDepRequest(); // Amount 1000

        Long accountNumber = AccountTestData.correctAccNumber;
        Account account = AccountTestData.activePersonAccount();

        BigDecimal initialBalance = account.getBalance();
        when(accountRep.findByIdForUpdate(accountNumber))
                        .thenReturn(Optional.of(account));
        // 2. Act
        TransactionResponse response = txService.deposit(accountNumber, request);

        // 3. Assert
        assertNotNull(response);

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction transaction = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        ArgumentCaptor<FinancialLedger> ledgerCaptor = ArgumentCaptor.forClass(FinancialLedger.class);
        verify(ledgerRep, times(1)).save(ledgerCaptor.capture());
        FinancialLedger ledger = ledgerCaptor.getValue();

        assertEquals(initialBalance.add(request.amount()), account.getBalance());
        assertEquals(request.amount(), transaction.getAmount());
        assertEquals(accountNumber, transaction.getRecipient().getAccountNumber());
        assertEquals(accountNumber, response.recipientAccount());
        assertEquals(request.amount(), response.amount());
        assertEquals(request.amount(), log.getAmount());
        assertEquals(request.amount(), ledger.getAmount());
        assertEquals(TransactionType.DEPOSIT, response.type());
        assertEquals(TransactionStatus.APPROVED, response.status());
        assertEquals(response.type(), log.getType());
        assertEquals(response.type(), transaction.getType());
        assertEquals(response.type(), ledger.getType());
        assertEquals(transaction.getId(), log.getTransactionId());
        assertEquals(transaction.getId(), ledger.getTransaction().getId());
        assertEquals(accountNumber, ledger.getRecipient().getAccountNumber());
        assertEquals(accountNumber, Long.valueOf(log.getRecipientAccount()));

        verify(accountRep, times(1)).findByIdForUpdate(accountNumber);
    }

    @Test
    void deposit_ShouldThrow_ResourceNotFoundException() {
        // 1. Arrange
        DepositRequest request = TransactionTestData.validDepRequest();
        Long invalidAccNumber = AccountTestData.wrongAccNumber;

        when(accountRep.findByIdForUpdate(invalidAccNumber)).thenReturn(Optional.empty());
        // 2. Act 3. Assert
        assertThrows(ResourceNotFoundException.class, () ->
                txService.deposit(invalidAccNumber, request));

        verify(accountRep, times(1)).findByIdForUpdate(invalidAccNumber);
        verifyNoInteractions(transactionRep, ledgerRep);
    }

    @Test
    void deposit_ShouldThrow_InvalidAccountStatusException_WhenAccountIsFrozen() {
        // 1. Arrange
        DepositRequest request = TransactionTestData.validDepRequest();
        Long accountNumber = AccountTestData.correctAccNumber;
        Account account = AccountTestData.frozenPersonAccount(); // FROZEN ACCOUNT
        BigDecimal initialBalance = account.getBalance();

        when(accountRep.findByIdForUpdate(accountNumber))
                .thenReturn(Optional.of(account));
        // 2. Act // 3. Assert
        assertThrows(InvalidAccountStatusException.class, () ->
                txService.deposit(accountNumber, request));
        assertEquals(initialBalance, account.getBalance());

        verify(accountRep, times(1)).findByIdForUpdate(accountNumber);
        verifyNoInteractions(transactionRep, ledgerRep);

    }

    @Test
    void withdraw() {
        // 1. Arrange
        WithdrawRequest request = TransactionTestData.validWithdrawRequest(); // 1000 withdraw attempt
        Long accountNumber = AccountTestData.correctAccNumber;
        Account account = AccountTestData.activePersonAccount(); // 12.000 balance
        BigDecimal initialBalance = account.getBalance();

        when(accountRep.findByIdForUpdate(accountNumber))
                .thenReturn(Optional.of(account));

        // 2. Act
        TransactionResponse response = txService.withdraw(accountNumber, request);

        // 3. Assert
        assertNotNull(response);

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();


        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        ArgumentCaptor<FinancialLedger> ledgerCaptor = ArgumentCaptor.forClass(FinancialLedger.class);
        verify(ledgerRep, times(1)).save(ledgerCaptor.capture());
        FinancialLedger ledger = ledgerCaptor.getValue();

        assertEquals(initialBalance.subtract(request.amount()), account.getBalance());
        assertEquals(TransactionStatus.APPROVED, response.status());
        assertEquals(TransactionStatus.APPROVED, tx.getStatus());
        assertEquals(TransactionType.WITHDRAW, response.type());
        assertEquals(TransactionType.WITHDRAW, ledger.getType());
        assertEquals(TransactionType.WITHDRAW, log.getType());
        assertEquals(accountNumber, tx.getSender().getAccountNumber());
        assertEquals(accountNumber, response.senderAccount());
        assertEquals(accountNumber, ledger.getSender().getAccountNumber());
        assertEquals(accountNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(request.amount(), response.amount());
        assertEquals(request.amount(), tx.getAmount());
        assertEquals(request.amount(), ledger.getAmount());
        assertEquals(request.amount(), log.getAmount());


        verify(accountRep, times(1)).findByIdForUpdate(accountNumber);
    }

    @Test
    void withdraw_ShouldThrow_InsufficientBalanceException() {
        // 1. Arrange
        WithdrawRequest request = TransactionTestData.highWithdrawRequest(); // 1000000000 withdraw attempt
        Long accountNumber = AccountTestData.correctAccNumber;
        Account account = AccountTestData.activePersonAccount(); // 12.000 balance
        BigDecimal initialBalance = account.getBalance();

        when(accountRep.findByIdForUpdate(accountNumber))
                .thenReturn(Optional.of(account));

        // 2. Act 3. Assert
        assertThrows(InsufficientBalanceException.class, () ->
                txService.withdraw(accountNumber, request));
        assertEquals(initialBalance, account.getBalance());

        verify(accountRep, times(1)).findByIdForUpdate(accountNumber);
        verifyNoInteractions(ledgerRep);
    }

    @Test
    void withdraw_ShouldThrow_ResourceNotFoundException() {
        // 1. Assert
        WithdrawRequest request = TransactionTestData.validWithdrawRequest();
        Long invalidAccNumber = AccountTestData.wrongAccNumber;

        when(accountRep.findByIdForUpdate(invalidAccNumber)).thenReturn(Optional.empty());
        // 2. Act 3. Assert
        assertThrows(ResourceNotFoundException.class, () ->
                txService.withdraw(invalidAccNumber, request));

        verify(accountRep, times(1)).findByIdForUpdate(invalidAccNumber);
        verifyNoInteractions(transactionRep, ledgerRep);
    }

    @Test
    void withdraw_ShouldThrow_InvalidAccountStatusException_WhenFrozenAccount() {
        // 1. Arrange
        WithdrawRequest request = TransactionTestData.validWithdrawRequest();
        Long accountNumber = AccountTestData.correctAccNumber;
        Account account = AccountTestData.frozenPersonAccount();
        BigDecimal initialBalance = account.getBalance();

        when(accountRep.findByIdForUpdate(accountNumber))
                .thenReturn(Optional.of(account));

        // 2. Act 3. Assert
        assertThrows(InvalidAccountStatusException.class, () ->
                txService.withdraw(accountNumber, request));
        assertEquals(initialBalance, account.getBalance());

        verify(accountRep, times(1)).findByIdForUpdate(accountNumber);
        verifyNoInteractions(transactionRep, ledgerRep);
    }



    @Test
    void transfer() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        TransferRequest request = TransactionTestData.validTransferRequest();
        Account sender = AccountTestData.activePersonAccount(); // 11111111L
        Account recipient = AccountTestData.activePersonAccount2(); // 2222222L
        BigDecimal senderInitialBalance = sender.getBalance();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByEmailOrPhoneForUpdate(request.recipientEmail()))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        TransactionResponse response = txService.transfer(senderAccNumber, request);

        // 3. Assert

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<FinancialLedger> ledgerCaptor = ArgumentCaptor.forClass(FinancialLedger.class);
        verify(ledgerRep, times(1)).save(ledgerCaptor.capture());
        FinancialLedger ledger = ledgerCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(response);
        assertEquals(senderInitialBalance.subtract(request.amount()), sender.getBalance());
        assertEquals(recipientInitialBalance.add(request.amount()), recipient.getBalance());
        assertEquals(request.amount(), tx.getAmount());
        assertEquals(senderAccNumber, tx.getSender().getAccountNumber());
        assertEquals(recipient.getAccountNumber(), tx.getRecipient().getAccountNumber());
        assertEquals(tx.getAmount(), ledger.getAmount());
        assertEquals(tx.getAmount(), log.getAmount());
        assertEquals(TransactionType.TRANSFER, tx.getType());
        assertEquals(TransactionType.TRANSFER, ledger.getType());
        assertEquals(TransactionType.TRANSFER, log.getType());
        assertEquals(TransactionStatus.APPROVED, tx.getStatus());
        assertEquals(AttemptResult.SUCCESS, log.getAttemptResult());
        assertEquals(senderAccNumber, ledger.getSender().getAccountNumber());
        assertEquals(recipient.getAccountNumber(), ledger.getRecipient().getAccountNumber());
        assertEquals(senderAccNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(recipient.getAccountNumber(), Long.valueOf(log.getRecipientAccount()));
    }

    @Test
    void transfer_ShouldThrow_InvalidAccountStatusException_WhenAccountIsFrozen() {
        // 1. Arrange
        Long senderAccNumber = 12345678L;
        TransferRequest request = TransactionTestData.validTransferRequest();
        Account sender = AccountTestData.frozenPersonAccount(); // 11111111L
        Account recipient = AccountTestData.activePersonAccount2(); // 2222222L
        BigDecimal senderInitialBalance = sender.getBalance();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByEmailOrPhoneForUpdate(request.recipientEmail()))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        assertThrows(InvalidAccountStatusException.class, () ->
                txService.transfer(senderAccNumber, request));

        // 3. Assert
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(log);

        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(TransactionStatus.FAILED, tx.getStatus());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        assertEquals(senderAccNumber, tx.getSender().getAccountNumber());
        assertEquals(recipient, tx.getRecipient());

        assertEquals(senderAccNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(recipient.getAccountNumber(), Long.valueOf(log.getRecipientAccount()));

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void transfer_ShouldThrow_IllegalArgumentException_WhenRecipientDataIsEmpty() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        TransferRequest request = TransactionTestData.emptyTransferRequest();
        Account sender = AccountTestData.activePersonAccount(); // 11111111L
        Account recipient = AccountTestData.activePersonAccount2(); // 2222222L
        BigDecimal senderInitialBalance = sender.getBalance();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        // 2. Act
        assertThrows(IllegalArgumentException.class, () ->
                txService.transfer(senderAccNumber, request));

        // 3. Assert
        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());
        verifyNoInteractions(ledgerRep, transactionRep, logRepository);
    }

    @Test
    void transfer_ShouldThrow_ResourceNotFoundException_SenderNotFound() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        TransferRequest request = TransactionTestData.validTransferRequest();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.empty());

        // 2. Act 3. Assert
        assertThrows(ResourceNotFoundException.class, () ->
                txService.transfer(senderAccNumber, request));

        verifyNoInteractions(transactionRep, ledgerRep);
    }

    @Test
    void transfer_ShouldThrow_RecipientNotFoundException() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        Account sender = AccountTestData.activePersonAccount(); // 11111111L
        BigDecimal senderInitialBalance = sender.getBalance();
        TransferRequest request = TransactionTestData.validTransferRequest();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByEmailOrPhoneForUpdate(request.recipientEmail()))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(RecipientNotFoundException.class, () ->
                txService.transfer(senderAccNumber, request));

        // 3. Assert
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(log);
        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(TransactionStatus.FAILED, tx.getStatus());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(senderAccNumber, tx.getSender().getAccountNumber());
        assertEquals(senderAccNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(request.recipientEmail(), log.getRecipientAccount());
        assertEquals(request.amount(), tx.getAmount());
        assertEquals(request.amount(), log.getAmount());

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void transfer_ShouldThrow_InsufficientBalanceException() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        TransferRequest request = TransactionTestData.bigTransferRequest(); // amount = 100000000
        Account sender = AccountTestData.activePersonAccount(); // 11111111L
        Account recipient = AccountTestData.activePersonAccount2(); // 2222222L
        BigDecimal senderInitialBalance = sender.getBalance();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));
        when(accountRep.findByEmailOrPhoneForUpdate(request.recipientEmail()))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        assertThrows(InsufficientBalanceException.class, () ->
                txService.transfer(senderAccNumber, request));

        // 3. Assert

        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(log);

        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(TransactionStatus.FAILED, tx.getStatus());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(FailureReason.INSUFFICIENT_BALANCE, log.getFailureReason());

        assertEquals(request.amount(), tx.getAmount());
        assertEquals(request.amount(), log.getAmount());

        assertEquals(senderAccNumber, tx.getSender().getAccountNumber());
        assertEquals(recipient.getAccountNumber(), tx.getRecipient().getAccountNumber());

        assertEquals(senderAccNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(recipient.getAccountNumber(), Long.valueOf(log.getRecipientAccount()));

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void newCardPayment() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        CardPayment request = TransactionTestData.validCardPayment();
        Account recipient = AccountTestData.activePersonAccount();
        Account sender = AccountTestData.activePersonAccount2();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(accountRep.findByCardNumberForUpdate(request.cardNumber()))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByIdForUpdate(recipientAccNumber))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        TransactionResponse response = txService.newCardPayment(recipientAccNumber, request);

        // 3. Assert
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        ArgumentCaptor<FinancialLedger> ledgerCaptor = ArgumentCaptor.forClass(FinancialLedger.class);
        verify(ledgerRep, times(1)).save(ledgerCaptor.capture());
        FinancialLedger ledger = ledgerCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(log);
        assertNotNull(ledger);

        assertEquals(senderInitialBalance.subtract(request.amount()), sender.getBalance());
        assertEquals(recipientInitialBalance.add(request.amount()), recipient.getBalance());

        assertEquals(TransactionStatus.APPROVED, tx.getStatus());
        assertEquals(AttemptResult.SUCCESS, log.getAttemptResult());

        assertEquals(TransactionType.CARD_PAYMENT, tx.getType());
        assertEquals(TransactionType.CARD_PAYMENT, log.getType());
        assertEquals(TransactionType.CARD_PAYMENT, ledger.getType());

        assertEquals(request.externalReference(), tx.getExternalReference());
        assertEquals(request.externalReference(), log.getExternalReference());

        assertEquals(request.amount(), tx.getAmount());
        assertEquals(request.amount(), log.getAmount());
        assertEquals(request.amount(), ledger.getAmount());
    }

    @Test
    void newCardPayment_ShouldThrow_UnauthorizedCardPaymentException_ForDuplicatedRequests() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        CardPayment request = TransactionTestData.validCardPayment();
        Account recipient = AccountTestData.activePersonAccount();
        Account sender = AccountTestData.activePersonAccount2();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(transactionRep.existsByExternalReference(request.externalReference()))
                .thenReturn(true); // ExternalReference already exists in the database

        // 2. Act
        assertThrows(UnauthorizedCardPaymentException.class, () ->
                txService.newCardPayment(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(TransactionType.CARD_PAYMENT, log.getType());
        assertEquals(FailureReason.DUPLICATED, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        assertEquals(request.amount(), log.getAmount());
        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(request.externalReference(), log.getExternalReference());

        verifyNoInteractions(accountRep, ledgerRep);
    }

    @Test
    void newCardPayment_ShouldThrow_UnauthorizedCardPaymentException_WhenInvalidCardNumber() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        CardPayment request = TransactionTestData.validCardPayment();
        Account recipient = AccountTestData.activePersonAccount();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(accountRep.findByCardNumberForUpdate(request.cardNumber()))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(UnauthorizedCardPaymentException.class, () ->
                txService.newCardPayment(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(request.cardNumber(), log.getSenderAccount());
        assertEquals(recipientAccNumber, Long.valueOf(log.getRecipientAccount()));
        assertEquals(request.amount(), log.getAmount());

        assertEquals(TransactionType.CARD_PAYMENT, log.getType());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(FailureReason.SENDER_ACCOUNT_NOT_FOUND, log.getFailureReason());

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void newCardPayment_ShouldThrow_UnauthorizedCardPaymentException_WhenFrozenAccount() {
        // 1. Arrange
        Long recipientAccNumber = 12345678L;
        CardPayment request = TransactionTestData.validCardPayment();
        Account recipient = AccountTestData.frozenPersonAccount();
        Account sender = AccountTestData.activePersonAccount2();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(accountRep.findByCardNumberForUpdate(request.cardNumber()))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByIdForUpdate(recipientAccNumber))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        assertThrows(UnauthorizedCardPaymentException.class, () ->
                txService.newCardPayment(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipientInitialBalance, recipient.getBalance());
        assertEquals(senderInitialBalance, sender.getBalance());

        assertEquals(sender.getAccountNumber(), Long.valueOf(log.getSenderAccount()));
        assertEquals(request.cardNumber(), sender.getCardNumber());
        assertEquals(recipientAccNumber, recipient.getAccountNumber());
        assertEquals(recipientAccNumber, Long.valueOf(log.getRecipientAccount()));
        assertEquals(request.amount(), log.getAmount());

        assertEquals(TransactionType.CARD_PAYMENT, log.getType());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(FailureReason.ACCOUNT_FROZEN, log.getFailureReason());

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void newCardPayment_ShouldThrow_UnauthorizedCardPaymentException_WhenInsufficientBalance() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        CardPayment request = TransactionTestData.bigCardPayment(); // amount = 1000000000
        Account recipient = AccountTestData.activePersonAccount();
        Account sender = AccountTestData.activePersonAccount2();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(accountRep.findByCardNumberForUpdate(request.cardNumber()))
                .thenReturn(Optional.of(sender));

        when(accountRep.findByIdForUpdate(recipientAccNumber))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        assertThrows(UnauthorizedCardPaymentException.class, () ->
                txService.newCardPayment(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(log);

        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(recipientAccNumber, tx.getRecipient().getAccountNumber());
        assertEquals(request.cardNumber(), tx.getSender().getCardNumber());
        assertEquals(sender.getAccountNumber(), tx.getSender().getAccountNumber());

        assertEquals(TransactionStatus.FAILED, tx.getStatus());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(FailureReason.INSUFFICIENT_BALANCE, log.getFailureReason());
        assertEquals(TransactionType.CARD_PAYMENT, tx.getType());
        assertEquals(TransactionType.CARD_PAYMENT, log.getType());

        assertEquals(request.externalReference(), tx.getExternalReference());
        assertEquals(request.externalReference(), log.getExternalReference());

        verifyNoInteractions(ledgerRep);
    }

}