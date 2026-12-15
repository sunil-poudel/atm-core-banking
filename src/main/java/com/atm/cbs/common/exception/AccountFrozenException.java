package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class AccountFrozenException extends BankingException {
    public AccountFrozenException(String accountNumber) {
        super(
                "ERR_ACCOUNT_FROZEN",
                "Account Frozen",
                String.format(
                        "Account %s is under compliance or legal freeze; all movements are blocked", accountNumber),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
