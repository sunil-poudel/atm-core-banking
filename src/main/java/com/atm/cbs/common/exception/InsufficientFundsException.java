package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class InsufficientFundsException extends BankingException {

    public InsufficientFundsException(String accountNumber, long availableMinor, long requestedMinor) {
        super(
                "ERR_INSUFFICIENT_FUNDS",
                "Insufficient Funds",
                String.format(
                        "Account %s has available balance of %d, which is insufficient for requested debit of %d",
                        accountNumber, availableMinor, requestedMinor),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
