package org.example.services;

import org.example.dto.requests.AddPaymentRequest;
import org.example.dto.requests.ConfirmPayRequest;
import org.example.dto.requests.NewPaymentRequest;
import org.example.dto.requests.PayRequestUpdateWebhook;
import org.example.dto.responses.PaymentRequestResponse;
import org.example.entities.*;
import org.example.enums.*;
import org.example.exceptions.*;
import org.example.repositories.*;
import org.example.testdata.AccountTestData;
import org.example.testdata.PayRequestTestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentRequestServiceTest {

    @Mock
    private AccountRepository accountRep;
    @Mock
    private TransactionRepository transactionRep;
    @Mock
    private PaymentRequestRepository requestRep;
    @Mock
    private AuditLogsRepository logRepository;
    @Mock
    private LedgerRepository ledgerRep;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private PaymentRequestService reqService;

    @Test
    void newPaymentRequest() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        NewPaymentRequest request = PayRequestTestData.validRequest();
        Account recipient = AccountTestData.activePersonAccount();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(false);

        when(accountRep.findById(recipientAccNumber))
                .thenReturn(Optional.of(recipient));

        // 2. Act
        PaymentRequestResponse response = reqService.newPaymentRequest(recipientAccNumber, request);

        // 3. Assert
        ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRep, times(1)).save(txCaptor.capture());
        Transaction tx = txCaptor.getValue();

        ArgumentCaptor<PaymentRequest> requestCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(requestRep, times(1)).save(requestCaptor.capture());
        PaymentRequest payRequest = requestCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(tx);
        assertNotNull(payRequest);
        assertNotNull(log);

        assertNull(tx.getSender());
        assertNull(payRequest.getSender());
        assertNotNull(payRequest.getPaymentCode());

        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(request.externalReference(), tx.getExternalReference());
        assertEquals(request.externalReference(), payRequest.getExternalReference());
        assertEquals(request.externalReference(), log.getExternalReference());
        assertEquals(request.externalReference(), response.externalReference());

        assertEquals(request.amount(), tx.getAmount());
        assertEquals(request.amount(), payRequest.getAmount());
        assertEquals(request.amount(), log.getAmount());
        assertEquals(request.amount(), response.amount());

        assertEquals(TransactionType.PAYMENT_REQUEST, tx.getType());
        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());

        assertEquals(TransactionStatus.PENDING, tx.getStatus());
        assertEquals(PaymentRequestStatus.PENDING, payRequest.getStatus());
        assertEquals(PaymentRequestStatus.PENDING, response.status());
        assertEquals(AttemptResult.PENDING, log.getAttemptResult());

        assertEquals(request.paymentMethod(), payRequest.getPaymentMethod());
        assertEquals(request.paymentMethod(), tx.getPaymentMethod());
        assertEquals(request.paymentMethod(), response.paymentMethod());

        assertEquals(recipientAccNumber, tx.getRecipient().getAccountNumber());
        assertEquals(recipientAccNumber, payRequest.getRecipient().getAccountNumber());
        assertEquals(recipientAccNumber, response.recipientAccount());

        assertEquals(payRequest.getPaymentCode(), response.paymentCode());
    }

    @Test
    void newPaymentRequest_ShouldThrow_ResourceAlreadyRegisteredException_WhenDuplicatedExternalReference() {
        // 1. Arrange
        Long recipientAccNumber = 11111111L;
        NewPaymentRequest request = PayRequestTestData.validRequest();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(true);

        // 2. Act
        assertThrows(ResourceAlreadyRegisteredException.class, () ->
                reqService.newPaymentRequest(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipientAccNumber, Long.valueOf(log.getRecipientAccount()));
        assertEquals(FailureReason.DUPLICATED, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(request.amount(), log.getAmount());

        verifyNoInteractions(ledgerRep, transactionRep, accountRep);
    }

    @Test
    void newPaymentRequest_ShouldThrow_ResourceNotFoundException_WhenRecipientNotFound() {
        //1. Arrange
        Long invalidAccNumber = 12892312L;
        NewPaymentRequest request = PayRequestTestData.validRequest();

        when(accountRep.findById(invalidAccNumber))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(ResourceNotFoundException.class, () ->
                reqService.newPaymentRequest(invalidAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(request.externalReference(), log.getExternalReference());
        assertEquals(request.amount(), log.getAmount());
        assertEquals(invalidAccNumber, Long.valueOf(log.getRecipientAccount()));

        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(FailureReason.RECIPIENT_ACCOUNT_NOT_FOUND, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
    }

    @Test
    void completePaymentRequest() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        ConfirmPayRequest request = PayRequestTestData.validConfirmRequest();
        PaymentRequest payRequest = PayRequestTestData.pendingPayRequest();
        Transaction transaction = PayRequestTestData.pendingTransaction();
        Account sender = AccountTestData.activePersonAccount();
        Account recipient = payRequest.getRecipient();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(requestRep.findByPaymentCodeForUpdate(request.paymentCode()))
                .thenReturn(Optional.of(payRequest));
        when(transactionRep.findByIdForUpdate(payRequest.getTransaction().getId()))
                .thenReturn(Optional.of(transaction));
        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        // 2. Act
        PaymentRequestResponse response = reqService.completePaymentRequest(senderAccNumber, request);

        ArgumentCaptor<FinancialLedger> ledgerCaptor = ArgumentCaptor.forClass(FinancialLedger.class);
        verify(ledgerRep, times(1)).save(ledgerCaptor.capture());
        FinancialLedger ledger = ledgerCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        ArgumentCaptor<PayRequestUpdateWebhook> eventCaptor = ArgumentCaptor.forClass(PayRequestUpdateWebhook.class);
        verify(eventPublisher, times(1)).publishEvent(eventCaptor.capture());
        PayRequestUpdateWebhook webhook = eventCaptor.getValue();

        assertNotNull(response);
        assertNotNull(ledger);
        assertNotNull(log);
        assertNotNull(webhook);

        assertEquals(sender.getBalance(), senderInitialBalance.subtract(request.amount()));
        assertEquals(recipient.getBalance(), recipientInitialBalance.add(request.amount()));

        assertEquals(request.amount(), response.amount());
        assertEquals(response.amount(), ledger.getAmount());
        assertEquals(response.amount(), log.getAmount());

        assertEquals(senderAccNumber, response.senderAccount());
        assertEquals(recipient.getAccountNumber(), response.recipientAccount());

        assertEquals(transaction.getId(), response.transactionId());
        assertEquals(payRequest.getId(), response.payRequestId());
        assertEquals(transaction.getId(), payRequest.getTransaction().getId());

        assertEquals(PaymentRequestStatus.PAID, response.status());
        assertEquals(PaymentRequestStatus.PAID, payRequest.getStatus());
        assertEquals(transaction.getPaymentMethod(), response.paymentMethod());
        assertEquals(payRequest.getPaymentMethod(), response.paymentMethod());

        assertEquals(TransactionType.PAYMENT_REQUEST, transaction.getType());

        assertEquals(request.paymentCode(), payRequest.getPaymentCode());
        assertEquals(transaction.getExternalReference(), response.externalReference());
        assertEquals(response.externalReference(), payRequest.getExternalReference());

        assertEquals(webhook.transactionId(), transaction.getId());
        assertEquals(webhook.payRequestId(), payRequest.getId());
        assertEquals(webhook.amount(), request.amount());
        assertEquals(webhook.senderAccount(), sender.getAccountNumber());
        assertEquals(webhook.recipientAccount(), recipient.getAccountNumber());
        assertEquals(webhook.paymentMethod(), transaction.getPaymentMethod());
        assertEquals(webhook.senderAccount(), sender.getAccountNumber());
        assertEquals(webhook.status(), payRequest.getStatus());
    }

    @Test
    void completePaymentRequest_ShouldThrow_ResourceNotFoundException_WhenInvalidPaymentCode() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        ConfirmPayRequest request = PayRequestTestData.invalidConfirmRequest();
        Account sender = AccountTestData.activePersonAccount();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(requestRep.findByPaymentCodeForUpdate(request.paymentCode()))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(ResourceNotFoundException.class, () ->
                reqService.completePaymentRequest(senderAccNumber, request));

        // 3. Arrange
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(senderAccNumber, Long.valueOf(log.getSenderAccount()));
        assertEquals(request.amount(), log.getAmount());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());
        assertEquals(FailureReason.PAYMENT_REQUEST_NOT_FOUND, log.getFailureReason());
        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());

        assertEquals(senderInitialBalance, sender.getBalance());

        verifyNoInteractions(ledgerRep, transactionRep, eventPublisher);
    }

    @Test
    void completePaymentRequest_ShouldThrow_ResourceNotFoundException_WhenTransactionNotFound() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        ConfirmPayRequest request = PayRequestTestData.validConfirmRequest();
        PaymentRequest payRequest = PayRequestTestData.pendingPayRequest();
        Account sender = AccountTestData.activePersonAccount();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(requestRep.findByPaymentCodeForUpdate(request.paymentCode()))
                .thenReturn(Optional.of(payRequest));

        when(transactionRep.findByIdForUpdate(payRequest.getTransaction().getId()))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(ResourceNotFoundException.class, () ->
                reqService.completePaymentRequest(senderAccNumber, request));

        // 3. Arrange
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);
        assertNull(log.getTransactionId());

        assertEquals(request.amount(), payRequest.getAmount());
        assertEquals(request.amount(), log.getAmount());
        assertEquals(senderInitialBalance, sender.getBalance());


        assertEquals(FailureReason.TRANSACTION_NOT_FOUND, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        assertEquals(log.getPaymentRequestId(), payRequest.getId());
        assertEquals(payRequest.getExternalReference(), log.getExternalReference());

        verifyNoInteractions(ledgerRep, accountRep, eventPublisher);
    }

    @Test
    void completePaymentRequest_ShouldThrow_InsufficientBalanceException() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        ConfirmPayRequest request = PayRequestTestData.bigConfirmRequest();
        PaymentRequest payRequest = PayRequestTestData.bigPendingPayRequest();
        Transaction transaction = PayRequestTestData.bigPendingTransaction();
        Account sender = AccountTestData.activePersonAccount();
        Account recipient = payRequest.getRecipient();
        BigDecimal recipientInitialBalance = recipient.getBalance();
        BigDecimal senderInitialBalance = sender.getBalance();

        when(requestRep.findByPaymentCodeForUpdate(request.paymentCode()))
                .thenReturn(Optional.of(payRequest));
        when(transactionRep.findByIdForUpdate(payRequest.getTransaction().getId()))
                .thenReturn(Optional.of(transaction));
        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.of(sender));

        // 2. Act
        assertThrows(InsufficientBalanceException.class, () ->
                reqService.completePaymentRequest(senderAccNumber, request));
        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(senderInitialBalance, sender.getBalance());
        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(recipient.getAccountNumber(), transaction.getRecipient().getAccountNumber());
        assertEquals(transaction.getRecipient().getAccountNumber(), payRequest.getRecipient().getAccountNumber());
        assertEquals(recipient.getAccountNumber(), Long.valueOf(log.getRecipientAccount()));

        assertEquals(request.paymentCode(), payRequest.getPaymentCode());
        assertEquals(transaction.getPaymentMethod(), payRequest.getPaymentMethod());
        assertEquals(request.amount(), payRequest.getAmount());
        assertEquals(payRequest.getAmount(), transaction.getAmount());
        assertEquals(transaction.getAmount(), log.getAmount());

        assertEquals(transaction.getId(), log.getTransactionId());
        assertEquals(transaction.getId(), payRequest.getTransaction().getId());
        assertEquals(payRequest.getId(), log.getPaymentRequestId());

        assertEquals(FailureReason.INSUFFICIENT_BALANCE, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        assertEquals(transaction.getExternalReference(), payRequest.getExternalReference());
        assertEquals(payRequest.getExternalReference(), log.getExternalReference());

        verifyNoInteractions(ledgerRep, eventPublisher);
    }

    @Test
    void completePaymentRequest_ShouldThrow_ResourceNotFoundException_WhenSenderNotFound() {
        // 1. Arrange
        Long senderAccNumber = 11111111L;
        ConfirmPayRequest request = PayRequestTestData.validConfirmRequest();
        PaymentRequest payRequest = PayRequestTestData.pendingPayRequest();
        Transaction transaction = PayRequestTestData.pendingTransaction();
        Account recipient = transaction.getRecipient();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(requestRep.findByPaymentCodeForUpdate(request.paymentCode()))
                .thenReturn(Optional.of(payRequest));
        when(transactionRep.findByIdForUpdate(payRequest.getTransaction().getId()))
                .thenReturn(Optional.of(transaction));
        when(accountRep.findByIdForUpdate(senderAccNumber))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(ResourceNotFoundException.class, () ->
                reqService.completePaymentRequest(senderAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipient.getBalance(), recipientInitialBalance);

        assertEquals(recipient, transaction.getRecipient());
        assertEquals(recipient.getAccountNumber(), Long.valueOf(log.getRecipientAccount()));

        assertEquals(transaction.getId(), log.getTransactionId());
        assertEquals(transaction.getId(), payRequest.getTransaction().getId());
        assertEquals(payRequest.getId(), log.getPaymentRequestId());

        assertEquals(request.amount(), transaction.getAmount());
        assertEquals(transaction.getAmount(), payRequest.getAmount());
        assertEquals(payRequest.getAmount(), log.getAmount());

        verifyNoInteractions(ledgerRep, eventPublisher);
    }

    @Test
    void addPaymentRequest() {
        // 1. Arrange
        Long recipientAccNumber = 22222222L;
        AddPaymentRequest request = PayRequestTestData.validAddRequest();
        Transaction transaction = PayRequestTestData.pendingTransaction();
        Account recipient = transaction.getRecipient();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(false);
        when(accountRep.findById(recipientAccNumber))
                .thenReturn(Optional.of(recipient));
        when(transactionRep.findByIdForUpdate(request.transactionId()))
                .thenReturn(Optional.of(transaction));

        // 2. Act
        PaymentRequestResponse response = reqService.addPaymentRequest(recipientAccNumber, request);

        // 3. Assert
        ArgumentCaptor<PaymentRequest> reqCaptor = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(requestRep, times(1)).save(reqCaptor.capture());
        PaymentRequest newPayRequest = reqCaptor.getValue();

        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(newPayRequest);
        assertNotNull(log);
        assertNotNull(newPayRequest.getPaymentCode());

        assertEquals(recipientAccNumber, transaction.getRecipient().getAccountNumber());
        assertEquals(recipientAccNumber, newPayRequest.getRecipient().getAccountNumber());

        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(transaction.getAmount(), newPayRequest.getAmount());
        assertEquals(request.transactionId(), transaction.getId());
        assertEquals(transaction.getId(), newPayRequest.getTransaction().getId());

        assertEquals(request.paymentMethod(), newPayRequest.getPaymentMethod());

        assertEquals(TransactionStatus.PENDING, transaction.getStatus());
        assertEquals(PaymentRequestStatus.PENDING, newPayRequest.getStatus());
        assertEquals(AttemptResult.PENDING, log.getAttemptResult());
        assertNull(transaction.getCompletedAt());

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void addPaymentRequest_ShouldThrow_ResourceAlreadyRegisteredException_WhenDuplicatedExternalReference() {
        // 1. Arrange
        Long recipientAccNumber = 22222222L;
        AddPaymentRequest request = PayRequestTestData.validAddRequest();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(true);

        //2. Act
        assertThrows(ResourceAlreadyRegisteredException.class, () ->
                reqService.addPaymentRequest(recipientAccNumber, request));

        // 3. Arrange
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipientAccNumber, Long.valueOf(log.getRecipientAccount()));

        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(FailureReason.DUPLICATED, log.getFailureReason());
        assertEquals(request.externalReference(), log.getExternalReference());

        verifyNoInteractions(ledgerRep, accountRep, transactionRep);
    }

    @Test
    void addPaymentRequest_ShouldThrow_ResourceNotFoundException_WhenRecipientNotFound() {
        // 1. Arrange
        Long invalidRecipientAccNumber = 18284824L;
        AddPaymentRequest request = PayRequestTestData.validAddRequest();
        Transaction transaction = PayRequestTestData.pendingTransaction();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(false);
        when(accountRep.findById(invalidRecipientAccNumber))
                .thenReturn(Optional.empty());

        // 2. Act
        assertThrows(ResourceNotFoundException.class, () ->
                reqService.addPaymentRequest(invalidRecipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(invalidRecipientAccNumber, Long.valueOf(log.getRecipientAccount()));
        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(FailureReason.RECIPIENT_ACCOUNT_NOT_FOUND, log.getFailureReason());
        assertEquals(request.externalReference(), log.getExternalReference());

        verifyNoInteractions(ledgerRep, transactionRep);
    }

    @Test
    void addPaymentRequest_ShouldThrow_UnauthorizedAccessException_WhenRequestSenderIsDifferentFromTxRecipient() {
        // 1. Arrange
        Long differentAcc = 11111111L;
        AddPaymentRequest request = PayRequestTestData.validAddRequest();
        Transaction transaction = PayRequestTestData.pendingTransaction();
        Account account = PayRequestTestData.activePersonAccount(); // TransactionRecipient is activePersonAccount2()
        BigDecimal recipientInitialBalance = account.getBalance();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(false);
        when(accountRep.findById(differentAcc))
                .thenReturn(Optional.of(account));
        when(transactionRep.findByIdForUpdate(request.transactionId()))
                .thenReturn(Optional.of(transaction));

        // 2. Act
        assertThrows(UnauthorizedAccessException.class, () ->
                reqService.addPaymentRequest(differentAcc, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(request.externalReference(), log.getExternalReference());
        assertEquals(differentAcc, Long.valueOf(log.getRecipientAccount()));
        assertEquals(transaction.getAmount(), log.getAmount());

        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(FailureReason.NOT_AUTHORIZED, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        verifyNoInteractions(ledgerRep);
    }

    @Test
    void addPaymentRequest_ShouldThrow_InvalidStatusException_WhenTransactionIsNotPending() {
        // 1. Arrange
        Long recipientAccNumber = 22222222L;
        AddPaymentRequest request = PayRequestTestData.validAddRequest();
        Transaction transaction = PayRequestTestData.approvedTransaction();
        Account recipient = transaction.getRecipient();
        BigDecimal recipientInitialBalance = recipient.getBalance();

        when(requestRep.existsByExternalReference(request.externalReference()))
                .thenReturn(false);
        when(accountRep.findById(recipientAccNumber))
                .thenReturn(Optional.of(recipient));
        when(transactionRep.findByIdForUpdate(request.transactionId()))
                .thenReturn(Optional.of(transaction));

        // 2. Act
        assertThrows(InvalidStatusException.class, () ->
                reqService.addPaymentRequest(recipientAccNumber, request));

        // 3. Assert
        ArgumentCaptor<AuditLogs> logCaptor = ArgumentCaptor.forClass(AuditLogs.class);
        verify(logRepository, times(1)).save(logCaptor.capture());
        AuditLogs log = logCaptor.getValue();

        assertNotNull(log);

        assertEquals(recipientInitialBalance, recipient.getBalance());

        assertEquals(request.transactionId(), log.getTransactionId());
        assertEquals(recipientAccNumber, transaction.getRecipient().getAccountNumber());
        assertEquals(recipientAccNumber, Long.valueOf(log.getRecipientAccount()));
        assertEquals(request.externalReference(), log.getExternalReference());

        assertEquals(TransactionType.PAYMENT_REQUEST, log.getType());
        assertEquals(FailureReason.INVALID_TRANSACTION_STATUS, log.getFailureReason());
        assertEquals(AttemptResult.FAILED, log.getAttemptResult());

        verifyNoInteractions(ledgerRep);
    }
}