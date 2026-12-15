package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidAccountStateException extends BankingException {
    public InvalidAccountStateException(String message) {
        super("ERR_INVALID_ACCOUNT_STATE", "Invalid Account State", message, HttpStatus.BAD_REQUEST);
    }
}
