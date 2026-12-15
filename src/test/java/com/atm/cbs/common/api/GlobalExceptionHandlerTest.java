package com.atm.cbs.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.MakerCannotBeCheckerException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Should translate InsufficientFundsException to RFC 9457 ProblemDetail 422")
    void testInsufficientFundsHandling() {
        InsufficientFundsException ex = new InsufficientFundsException("001-SAV-102", 14000, 20000);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/teller/transactions/withdrawal");

        ProblemDetail problem = handler.handleBankingException(ex, request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY.value());
        assertThat(problem.getTitle()).isEqualTo("Insufficient Funds");
        assertThat(problem.getProperties()).containsEntry("errorCode", "ERR_INSUFFICIENT_FUNDS");
        assertThat(problem.getDetail()).contains("001-SAV-102");
    }

    @Test
    @DisplayName("Should translate MakerCannotBeCheckerException to RFC 9457 ProblemDetail 403")
    void testMakerCannotBeCheckerHandling() {
        MakerCannotBeCheckerException ex = new MakerCannotBeCheckerException(12L, 45L);
        MockHttpServletRequest request =
                new MockHttpServletRequest("POST", "/api/v1/maker-checker/requests/45/approve");

        ProblemDetail problem = handler.handleBankingException(ex, request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Maker Cannot Be Checker");
        assertThat(problem.getProperties()).containsEntry("errorCode", "ERR_MAKER_CANNOT_BE_CHECKER");
    }

    @Test
    @DisplayName("Should translate ResourceNotFoundException to RFC 9457 ProblemDetail 404")
    void testResourceNotFoundHandling() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Account", "001-SAV-999");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/accounts/001-SAV-999");

        ProblemDetail problem = handler.handleBankingException(ex, request);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("Resource Not Found");
        assertThat(problem.getProperties()).containsEntry("errorCode", "ERR_RESOURCE_NOT_FOUND");
    }
}
