package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class NonZeroBalanceException extends BankingException {
    public NonZeroBalanceException(String accountNumber, long balance) {
        super(
                "ERR_ACCOUNT_NON_ZERO_BALANCE",
                "Non-Zero Balance",
                String.format(
                        "Cannot close account %s: ledger balance must be zero (current: %d)", accountNumber, balance),
                HttpStatus.CONFLICT);
    }
}
