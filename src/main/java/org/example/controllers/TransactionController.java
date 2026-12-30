package org.example.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.example.dto.requests.CardPayment;
import org.example.dto.requests.DepositRequest;
import org.example.dto.requests.TransferRequest;
import org.example.dto.requests.WithdrawRequest;
import org.example.dto.responses.TransactionResponse;
import org.example.services.TransactionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService txService;

    public TransactionController(TransactionService txService) {
        this.txService = txService;
    }


    @PostMapping("/deposit")
    public ResponseEntity<TransactionResponse> deposit(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DepositRequest request) {

        Long userId = Long.valueOf(jwt.getSubject());
        TransactionResponse response = txService.deposit(userId, request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }


    @PostMapping("/withdraw")
    public ResponseEntity<TransactionResponse> withdraw(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody WithdrawRequest request) {

        Long userId = Long.valueOf(jwt.getSubject());
        TransactionResponse response = txService.withdraw(userId, request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/transfer")
    public ResponseEntity<TransactionResponse> transfer(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TransferRequest request) {

        Long userId = Long.valueOf(jwt.getSubject());
        TransactionResponse response = txService.transfer(userId, request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PostMapping("/{accountNumber}/cardpayment")
    public ResponseEntity<TransactionResponse> cardPayment(
            @PathVariable @Min(value = 10000000) Long accountNumber,
            @Valid @RequestBody CardPayment request) {

        TransactionResponse response = txService.newCardPayment(accountNumber, request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
