package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class TillNotOpenException extends BankingException {
    public TillNotOpenException(String tillCode) {
        super(
                "ERR_TILL_NOT_OPEN",
                "Till Not Open",
                String.format("Teller till '%s' is not open for transactions", tillCode),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
