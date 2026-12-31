package org.example.controllers;

import jakarta.validation.Valid;
import org.example.dto.requests.CreateAccountRequest;
import org.example.dto.requests.LoginRequest;
import org.example.dto.responses.AccountCreationResponse;
import org.example.dto.responses.BalanceResponse;
import org.example.dto.responses.LoginResponse;
import org.example.services.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated

public class AccountController {

    private final AccountService accService;

    public AccountController(AccountService accService) {
        this.accService = accService;
    }

    @PostMapping("/auth/register")
    public ResponseEntity<AccountCreationResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        AccountCreationResponse response = accService.createAccount(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> accountLogin(@Valid @RequestBody LoginRequest request) {

        LoginResponse response = accService.accountLogin(request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("/account/balance")
    public ResponseEntity<BalanceResponse> accountBalance(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.valueOf(jwt.getSubject());
        BalanceResponse response = accService.accountBalance(userId);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
