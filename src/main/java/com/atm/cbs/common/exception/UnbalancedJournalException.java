package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class UnbalancedJournalException extends BankingException {
    public UnbalancedJournalException(String batchRef, long debitSum, long creditSum) {
        super(
                "ERR_UNBALANCED_JOURNAL",
                "Unbalanced Journal Entry",
                String.format(
                        "Journal batch %s violates double-entry invariant: sum of debits (%d) != sum of credits (%d)",
                        batchRef, debitSum, creditSum),
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
