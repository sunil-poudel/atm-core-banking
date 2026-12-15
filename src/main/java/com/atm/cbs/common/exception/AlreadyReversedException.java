package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class AlreadyReversedException extends BankingException {
    public AlreadyReversedException(Long entryId, Long reversedByEntryId) {
        super(
                "ERR_ALREADY_REVERSED",
                "Entry Already Reversed",
                String.format("Journal entry %d is already reversed by entry %d", entryId, reversedByEntryId),
                HttpStatus.CONFLICT);
    }
}
