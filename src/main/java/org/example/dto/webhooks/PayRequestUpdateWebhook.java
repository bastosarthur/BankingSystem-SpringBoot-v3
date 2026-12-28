package org.example.dto.requests;

import org.example.entities.PaymentRequest;
import org.example.enums.PaymentMethod;
import org.example.enums.PaymentRequestStatus;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@JsonPropertyOrder({
        "transactionId",
        "payRequestId",
        "externalReference",
        "senderAccount",
        "recipientAccount",
        "paymentMethod",
        "status",
        "amount",
        "createdAt",
        "completedAt"})

public record PayRequestUpdateWebhook(
        Long transactionId,
        Long payRequestId,
        UUID externalReference,
        Long senderAccount,
        Long recipientAccount,
        PaymentMethod paymentMethod,
        BigDecimal amount,
        PaymentRequestStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {

    public PayRequestUpdateWebhook(PaymentRequest request) {
        this(
                request.getTransaction().getId(),
                request.getId(),
                request.getExternalReference(),
                request.getSender() != null ? request.getSender().getAccountNumber() : null,
                request.getRecipient().getAccountNumber(),
                request.getPaymentMethod(),
                request.getAmount(),
                request.getStatus(),
                request.getCreatedAt(),
                request.getCompletedAt() != null ? request.getCompletedAt() : null
        );
    }
}
