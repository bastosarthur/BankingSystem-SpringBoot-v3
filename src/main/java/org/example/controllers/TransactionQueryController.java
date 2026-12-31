package org.example.controllers;


import jakarta.validation.constraints.Min;
import org.example.dto.responses.TransactionResponse;
import org.example.enums.TransactionType;
import org.example.services.TransactionQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@Validated
@RequestMapping("/transactions")
public class TransactionQueryController {

    private final TransactionQueryService queryService;

    public TransactionQueryController(TransactionQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/find/{transactionId}")
    public ResponseEntity<TransactionResponse> findTransaction(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long transactionId) {

        Long userId = Long.valueOf(jwt.getSubject());
        TransactionResponse response = queryService.findTransaction(userId, transactionId);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/history")
    public ResponseEntity<List<TransactionResponse>> accountTxHistory(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());
        List<TransactionResponse> responseList = queryService.accountTxHistory(userId);

        return ResponseEntity.status(HttpStatus.OK).body(responseList);
    }

    @GetMapping(value = "/find", params = "date")
    public ResponseEntity<List<TransactionResponse>> accountTxByDate(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam LocalDate date) {

        Long userId = Long.valueOf(jwt.getSubject());
        List<TransactionResponse> responseList = queryService.accountTxByDate(userId, date);

        return ResponseEntity.status(HttpStatus.OK).body(responseList);
    }

    @GetMapping(value = "/{accountNumber}", params = "type")
    public ResponseEntity<List<TransactionResponse>> accountTxByType(
            @PathVariable @Min(value = 10000000) Long accountNumber,
            @RequestParam TransactionType type) {

        List<TransactionResponse> responseList = queryService.accountTxByType(accountNumber, type);

        return ResponseEntity.status(HttpStatus.OK).body(responseList);
    }
}
