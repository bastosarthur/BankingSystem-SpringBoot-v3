package org.example.testdata;

import org.example.dto.requests.DepositRequest;
import org.example.dto.requests.TransferRequest;
import org.example.dto.requests.WithdrawRequest;

import java.math.BigDecimal;

public class TransactionTestData {

    public static DepositRequest validDepRequest() {
        return new DepositRequest(
                BigDecimal.valueOf(1000));
    }

    public static WithdrawRequest validWithdrawRequest() {
        return new WithdrawRequest(
                BigDecimal.valueOf(1000));
    }

    public static WithdrawRequest highWithdrawRequest() {
        return new WithdrawRequest(
                BigDecimal.valueOf(10000000));
    }

    public static TransferRequest validTransferRequest() {
        return new TransferRequest(
                null,
                "anna@gmail.com",
                null,
                null,
                BigDecimal.valueOf(1000)
        );
    }

    public static TransferRequest invalidTransferRequest() {
        return new TransferRequest(
                null,
                "anna@gmail.com",
                null,
                null,
                BigDecimal.valueOf(100000000)
        );
    }
}
