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

    public static TransferRequest bigTransferRequest() {
        return new TransferRequest(
                null,
                "anna@gmail.com",
                null,
                null,
                BigDecimal.valueOf(100000000)
        );
    }

    public static TransferRequest emptyTransferRequest() {
        return new TransferRequest(
                null,
                null,
                null,
                null,
                BigDecimal.valueOf(1000)
        );
    }

    public static TransferRequest moreThan1RecipientDataTransferRequest() {
        return new TransferRequest(
                null,
                "neymar@gmail.com",
                null,
                null,
                BigDecimal.valueOf(1000)
        );
    }
}
