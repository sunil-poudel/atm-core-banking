package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class PostNoDebitException extends BankingException {
    public PostNoDebitException(String accountNumber) {
        super(
                "ERR_POST_NO_DEBIT",
                "Post No Debit Restricted",
                String.format("Account %s has Post-No-Debit flag active; debits are restricted", accountNumber),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
