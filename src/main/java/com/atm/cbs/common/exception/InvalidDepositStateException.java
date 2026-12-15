package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class InvalidDepositStateException extends BankingException {
    public InvalidDepositStateException(String message) {
        super("ERR_INVALID_DEPOSIT_STATE", "Invalid Deposit State", message, HttpStatus.CONFLICT);
    }
}
