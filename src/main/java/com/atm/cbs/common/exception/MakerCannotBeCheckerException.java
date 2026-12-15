package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class MakerCannotBeCheckerException extends BankingException {

    public MakerCannotBeCheckerException(Long userId, Long requestId) {
        super(
                "ERR_MAKER_CANNOT_BE_CHECKER",
                "Maker Cannot Be Checker",
                String.format(
                        "User %d is the maker of request %d and cannot approve their own submission",
                        userId, requestId),
                HttpStatus.FORBIDDEN);
    }
}
