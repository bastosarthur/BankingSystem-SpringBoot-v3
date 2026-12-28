package org.example.testdata;

import org.example.dto.requests.NewPaymentRequest;
import org.example.entities.Account;
import org.example.enums.AccountStatus;
import org.example.enums.AccountType;
import org.example.enums.PaymentMethod;

import java.math.BigDecimal;
import java.util.UUID;

public class PayRequestTestData {

    public static UUID externalReference = UUID.fromString("f47ac10b-58cc-4372-a567-0e02b2c3d472");

    public static NewPaymentRequest validRequest() {
        return new NewPaymentRequest(
                externalReference,
                PaymentMethod.PIX,
                BigDecimal.valueOf(1000));
    }

    /*
    public static PaymentRequest newPayRequest() {
        return new PaymentRequest(
                externalReference,
                activePersonAccount2(),
                activePersonAccount(),
                PaymentMethod.PIX,
                BigDecimal.valueOf(1000),
                validTx,


    }

     */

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

}
