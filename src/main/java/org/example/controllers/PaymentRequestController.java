package org.example.controllers;

import jakarta.annotation.PostConstruct;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.example.dto.requests.AddPaymentRequest;
import org.example.dto.requests.ConfirmPayRequest;
import org.example.dto.requests.NewPaymentRequest;
import org.example.dto.responses.PaymentRequestResponse;
import org.example.services.PaymentRequestService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/payments")
public class PaymentRequestController {

    private final PaymentRequestService reqService;

    public PaymentRequestController(PaymentRequestService reqService) {
        this.reqService = reqService;
    }

    @PostConstruct
    public void initialize() {
        System.out.println("PaymentRequestController has been initialized successfully.");
    }

    @PostMapping("new")
    public ResponseEntity<PaymentRequestResponse> newPaymentRequest(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NewPaymentRequest request) {

        Long userId = Long.valueOf(jwt.getSubject());
        PaymentRequestResponse response = reqService.newPaymentRequest(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/confirm")
    public ResponseEntity<PaymentRequestResponse> completePaymentRequest(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ConfirmPayRequest request) {

        Long userId = Long.valueOf(jwt.getSubject());
        PaymentRequestResponse response = reqService.completePaymentRequest(userId, request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/{id}/add")
    public ResponseEntity<PaymentRequestResponse> addPaymentRequest(
            @PathVariable @Min(value = 10000000) Long id,
            @Valid @RequestBody AddPaymentRequest request) {

        PaymentRequestResponse response = reqService.addPaymentRequest(id, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
