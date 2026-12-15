package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BankingException {
    public DuplicateResourceException(String resourceType, String field, Object value) {
        super(
                "ERR_DUPLICATE_RESOURCE",
                "Duplicate Resource",
                String.format("%s with %s '%s' already exists", resourceType, field, value),
                HttpStatus.CONFLICT);
    }
}
