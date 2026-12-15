package com.atm.cbs.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BankingException {

    public ResourceNotFoundException(String resourceType, Object identifier) {
        super(
                "ERR_RESOURCE_NOT_FOUND",
                "Resource Not Found",
                String.format("%s with identifier '%s' was not found", resourceType, identifier),
                HttpStatus.NOT_FOUND);
    }
}
