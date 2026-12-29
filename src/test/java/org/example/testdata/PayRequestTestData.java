package org.example.testdata;

import org.example.dto.requests.AddPaymentRequest;
import org.example.dto.requests.ConfirmPayRequest;
import org.example.dto.requests.NewPaymentRequest;
import org.example.entities.Account;
import org.example.entities.PaymentRequest;
import org.example.entities.Transaction;
import org.example.enums.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class PayRequestTestData {

    public static UUID externalReference = UUID.fromString("f47ac10b-58cc-4372-a567-0e02b2c3d472");
    public static UUID externalReference2 = UUID.fromString("f47ac10b-58cc-4372-a567-0e02b2c3d473");
    public static BigDecimal validAmount = BigDecimal.valueOf(1000);
    public static BigDecimal bigAmount = BigDecimal.valueOf(10000000);
    public static String pixPaymentCode =
            "00020126300014BR.GOV.BCB.PIX0108100000045204000053039865409150000." +
            "005802BR5913BANKINGSYSTEM6006RECIFE62290525f47ac10b58cc4372a5670e02b63041908";

    public static NewPaymentRequest validRequest() {
        return new NewPaymentRequest(
                externalReference,
                PaymentMethod.PIX,
                validAmount);
    }

    public static ConfirmPayRequest validConfirmRequest() {
        return new ConfirmPayRequest(
                pixPaymentCode,
                validAmount);
    }
    public static ConfirmPayRequest bigConfirmRequest() {
        return new ConfirmPayRequest(
                pixPaymentCode,
                bigAmount);
    }

    public static ConfirmPayRequest invalidConfirmRequest() {
        return new ConfirmPayRequest(
                "InvalidPaymentCode",
                validAmount);
    }

    public static Transaction pendingTransaction() {
        Transaction transaction = new Transaction(
                TransactionType.PAYMENT_REQUEST,
                null,
                activePersonAccount2(),
                validAmount,
                TransactionStatus.PENDING,
                PaymentMethod.PIX,
                externalReference);
        transaction.setId(1L);
        return transaction;
    }
    public static Transaction bigPendingTransaction() {
        Transaction transaction = new Transaction(
                TransactionType.PAYMENT_REQUEST,
                null,
                activePersonAccount2(),
                bigAmount,
                TransactionStatus.PENDING,
                PaymentMethod.PIX,
                externalReference);
        transaction.setId(1L);
        return transaction;
    }

    public static Transaction approvedTransaction() {
        Transaction transaction = new Transaction(
                TransactionType.PAYMENT_REQUEST,
                null,
                activePersonAccount2(),
                validAmount,
                TransactionStatus.APPROVED,
                PaymentMethod.PIX,
                externalReference);
        transaction.setId(1L);
        return transaction;
    }

    public static PaymentRequest pendingPayRequest() {
        PaymentRequest request = new PaymentRequest(
                externalReference,
                null,
                activePersonAccount2(),
                PaymentMethod.PIX,
                validAmount,
                pendingTransaction(),
                PaymentRequestStatus.PENDING);
        request.setPaymentCode(pixPaymentCode);
        request.setId(2L);
        request.setExpiresAt(LocalDateTime.now().plusDays(3));
        return request;
    }

    public static PaymentRequest bigPendingPayRequest() {
        PaymentRequest request = new PaymentRequest(
                externalReference,
                null,
                activePersonAccount2(),
                PaymentMethod.PIX,
                bigAmount,
                pendingTransaction(),
                PaymentRequestStatus.PENDING);
        request.setPaymentCode(pixPaymentCode);
        request.setId(2L);
        request.setExpiresAt(LocalDateTime.now().plusDays(3));
        return request;
    }

    public static Account activePersonAccount() {
        Account account = new Account(
                AccountType.PERSON,
                AccountStatus.ACTIVE,
                "12345678910",
                "Lionel Messi",
                "messi@gmail.com",
                "81981818181",
                "121212122121212"
        );
        account.setAccountNumber(11111111L);
        account.setBalance(BigDecimal.valueOf(10000.00));
        return account;
    }

    public static Account activePersonAccount2() {
        Account account = new Account(
                AccountType.PERSON,
                AccountStatus.ACTIVE,
                "12345678919",
                "Neymar Junior",
                "neymar@gmail.com",
                "81981818182",
                "121212122121213"
        );
        account.setAccountNumber(22222222L);
        account.setBalance(BigDecimal.valueOf(5000.00));
        return account;
    }

    public static AddPaymentRequest validAddRequest() {
        return new AddPaymentRequest(
                externalReference2,
                PaymentMethod.PIX,
                1L);
    }

}
