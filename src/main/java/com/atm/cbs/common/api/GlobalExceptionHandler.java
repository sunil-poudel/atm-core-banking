package com.atm.cbs.common.api;

import com.atm.cbs.common.exception.BankingException;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BankingException.class)
    public ProblemDetail handleBankingException(BankingException ex, HttpServletRequest request) {
        log.warn(
                "Banking business exception occurred [code: {}, uri: {}]: {}",
                ex.getErrorCode(),
                request.getRequestURI(),
                ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getHttpStatus(), ex.getMessage());
        problem.setTitle(ex.getTitle());
        problem.setType(URI.create("https://api.atm-core-banking.local/errors/" + ex.getErrorCode()));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("errorCode", ex.getErrorCode());
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.warn("Payload validation failed on URI: {}", request.getRequestURI());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "One or more request parameters failed validation criteria");
        problem.setTitle("Validation Failure");
        problem.setType(URI.create("https://api.atm-core-banking.local/errors/ERR_VALIDATION_FAILURE"));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("errorCode", "ERR_VALIDATION_FAILURE");
        problem.setProperty("timestamp", Instant.now().toString());

        List<InvalidParam> invalidParams = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            invalidParams.add(new InvalidParam(error.getField(), error.getDefaultMessage()));
        }
        problem.setProperty("invalidParams", invalidParams);
        return problem;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneralException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled internal server exception on URI: " + request.getRequestURI(), ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected internal server error occurred");
        problem.setTitle("Internal Server Error");
        problem.setType(URI.create("https://api.atm-core-banking.local/errors/ERR_INTERNAL_SERVER_ERROR"));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("errorCode", "ERR_INTERNAL_SERVER_ERROR");
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }

    public record InvalidParam(String field, String reason) {}
}
