package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class SameAccountTransferException extends BankingException {
    public SameAccountTransferException() {
        super(
                "ERR_SAME_ACCOUNT_TRANSFER",
                "Invalid Transfer",
                "Source and destination accounts cannot be identical",
                HttpStatus.BAD_REQUEST);
    }
}
