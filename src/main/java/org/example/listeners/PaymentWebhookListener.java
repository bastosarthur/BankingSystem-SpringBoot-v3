package org.example.listeners;

import org.example.clients.PayRequestWebHookClient;
import org.example.dto.requests.PayRequestUpdateWebhook;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PaymentWebhookListener {

    private final PayRequestWebHookClient webhookClient;

    public PaymentWebhookListener(PayRequestWebHookClient webhookClient) {
        this.webhookClient = webhookClient;
    }

    @Async // Optional: needs @EnableAsync on your main/config class
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentUpdated(PayRequestUpdateWebhook event) {
        try {
            webhookClient.notifyPaymentUpdate(event);
        } catch (Exception ex) {
            // Log failure (later you can replace this with a retry/outbox table)
            System.err.println("Webhook delivery failed for payRequest " + event.payRequestId() + ": " + ex.getMessage());
        }
    }
}
