package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class LimitExceededException extends BankingException {
    public LimitExceededException(String channel, long amount, long allowedLimit) {
        super(
                "ERR_LIMIT_EXCEEDED",
                "Transaction Limit Exceeded",
                String.format(
                        "Requested transaction amount %d on channel '%s' exceeds allowed limit of %d",
                        amount, channel, allowedLimit),
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
