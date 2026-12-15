package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class AccountNotActiveException extends BankingException {
    public AccountNotActiveException(String accountNumber, String currentState) {
        super(
                "ERR_ACCOUNT_NOT_ACTIVE",
                "Account Not Active",
                String.format(
                        "Account %s is currently in '%s' status and cannot process this operation",
                        accountNumber, currentState),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
