package org.example.testdata;

import org.example.dto.requests.*;
import org.example.entities.Account;
import org.example.entities.AccountCredentials;
import org.example.enums.AccountStatus;
import org.example.enums.AccountType;
import org.mindrot.jbcrypt.BCrypt;

import java.math.BigDecimal;

public class AccountTestData {

    public static Long correctAccNumber = 11111111L;
    public static Long correctAccNumber2 = 22222222L;

    public static Long wrongAccNumber = 12345610L;

    public static LoginRequest validLoginRequest() {
        return new LoginRequest(
                "12121212121",
                "Messi123*");
    }

    public static CreateAccountRequest validPersonRequest() {
        return new CreateAccountRequest(
                "Lionel Messi",
                "12345678910",
                "messi@gmail.com",
                "81981818181",
                AccountType.PERSON,
                "Messi123*"
        );
    }

    public static CreateAccountRequest invalidDocumentPersonRequest() {
        return new CreateAccountRequest(
                "Lionel Messi",
                "12345678910111090909",
                "messi@gmail.com",
                "81981818181",
                AccountType.PERSON,
                "Messi123*"
        );
    }

    // Mutable Entities MUST be methods so each test gets a fresh copy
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

    public static Account frozenPersonAccount() {
        Account account = new Account(
                AccountType.PERSON,
                AccountStatus.FROZEN,
                "12345678910",
                "Lionel Messi",
                "messi@gmail.com",
                "81981818181",
                "121212122121212"
        );
        account.setAccountNumber(12345678L);
        account.setBalance(BigDecimal.valueOf(12000.00));
        return account;
    }

    public static AccountCredentials validCredentials() {
        return new AccountCredentials(
                12345678L,
                BCrypt.hashpw("Messi123*", BCrypt.gensalt()));
    }
}
