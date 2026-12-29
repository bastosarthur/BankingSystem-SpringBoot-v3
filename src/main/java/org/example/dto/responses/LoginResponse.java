package org.example.dto.responses;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import org.example.entities.Account;
import org.example.enums.AccountStatus;
import org.example.enums.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@JsonPropertyOrder({
        "accountNumber",
        "status",
        "document",
        "cardNumber",
        "balance",
        "type",
        "createdAt",
        "email",
        "phone",
        "name"
})

public record LoginResponse(

    Long accountNumber,
    AccountStatus status,
    AccountType type,
    String document,
    String cardNumber,
    BigDecimal balance,
    LocalDateTime createdAt,
    String email,
    String phone,
    String name,
    String token) {

    public LoginResponse(Account account, String token) {
        this(
                account.getAccountNumber(),
                account.getStatus(),
                account.getType(),
                account.getType() == AccountType.PERSON ? account.getCpf() : account.getCnpj(),
                account.getCardNumber(),
                account.getBalance(),
                account.getCreatedAt(),
                account.getEmail(),
                account.getPhone(),
                account.getName(),
                token

        );
    }
}
