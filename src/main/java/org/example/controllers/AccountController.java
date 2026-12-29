package org.example.controllers;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.example.dto.requests.CreateAccountRequest;
import org.example.dto.requests.LoginRequest;
import org.example.dto.responses.AccountCreationResponse;
import org.example.dto.responses.BalanceResponse;
import org.example.dto.responses.LoginResponse;
import org.example.services.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/auth")
public class AccountController {

    private final AccountService accService;

    public AccountController(AccountService accService) {
        this.accService = accService;
    }

    @PostMapping("/register")
    public ResponseEntity<AccountCreationResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request) {

        AccountCreationResponse response = accService.createAccount(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @PostMapping("/login")
    public ResponseEntity<LoginResponse> accountLogin(@Valid @RequestBody LoginRequest request) {

        LoginResponse response = accService.accountLogin(request);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @GetMapping("{accountNumber}")
    public ResponseEntity<BalanceResponse> accountBalance(
            @PathVariable @Min(value = 10000000) Long accountNumber) {

        BalanceResponse response = accService.accountBalance(accountNumber);

        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
