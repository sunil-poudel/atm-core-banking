package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class ChequeOperationException extends BankingException {
    public ChequeOperationException(String code, String message) {
        super(code, "Cheque Restriction", message, HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
