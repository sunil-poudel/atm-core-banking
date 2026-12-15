package com.atm.cbs.customer.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.CustomerType;
import com.atm.cbs.customer.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER_SERVICE', 'BRANCH_MANAGER')")
    public ResponseEntity<ApiResponse<Customer>> createCustomer(@Valid @RequestBody CreateCustomerRequest request) {
        CustomerService.CreateCustomerCommand cmd = new CustomerService.CreateCustomerCommand(
                request.customerType(),
                request.firstName(),
                request.middleName(),
                request.lastName(),
                request.businessLegalName(),
                request.dateOfBirthOrInc(),
                request.taxIdentifier(),
                request.nationalIdNumber(),
                request.email(),
                request.phoneNumber(),
                request.addressLine1(),
                request.addressLine2(),
                request.city(),
                request.postalCode(),
                request.countryCode(),
                request.homeBranchId());
        Customer created = customerService.createCustomer(cmd);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TELLER', 'CUSTOMER_SERVICE', 'BRANCH_MANAGER', 'AUDITOR')")
    public ResponseEntity<ApiResponse<Customer>> getCustomerById(@PathVariable Long id) {
        Customer customer = customerService.getCustomerById(id);
        return ResponseEntity.ok(ApiResponse.of(customer));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('TELLER', 'CUSTOMER_SERVICE', 'BRANCH_MANAGER', 'AUDITOR')")
    public ResponseEntity<ApiResponse<List<Customer>>> searchCustomers(
            @RequestParam(name = "query", defaultValue = "") String query) {
        List<Customer> list = customerService.searchCustomers(query);
        return ResponseEntity.ok(ApiResponse.of(list));
    }

    public record CreateCustomerRequest(
            @NotNull CustomerType customerType,
            String firstName,
            String middleName,
            String lastName,
            String businessLegalName,
            @NotNull LocalDate dateOfBirthOrInc,
            @NotBlank String taxIdentifier,
            @NotBlank String nationalIdNumber,
            @NotBlank String email,
            @NotBlank String phoneNumber,
            @NotBlank String addressLine1,
            String addressLine2,
            @NotBlank String city,
            @NotBlank String postalCode,
            String countryCode,
            @NotNull Long homeBranchId) {}
}
