package org.example.services;

import org.example.dto.requests.NewPaymentRequest;
import org.example.dto.responses.PaymentRequestResponse;
import org.example.entities.Account;
import org.example.entities.AuditLogs;
import org.example.entities.PaymentRequest;
import org.example.entities.Transaction;
import org.example.enums.*;
import org.example.exceptions.ResourceAlreadyRegisteredException;
import org.example.exceptions.ResourceNotFoundException;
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
    }

    @Test
    void addPaymentRequest() {
    }
}