package com.atm.cbs.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.CustomerType;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.domain.RiskRating;
import com.atm.cbs.customer.repository.BlacklistRepository;
import com.atm.cbs.customer.repository.CustomerRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private BlacklistRepository blacklistRepository;

    private CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, blacklistRepository);
    }

    @Test
    @DisplayName("Should create customer with PENDING KYC status and unique CIF number")
    void testCreateCustomerSuccess() {
        when(blacklistRepository.findActiveByEntityName(anyString())).thenReturn(Optional.empty());

        Customer saved = new Customer();
        saved.setId(101L);
        saved.setCifNumber("CIF-IND-20261024-00101");
        saved.setCustomerType(CustomerType.INDIVIDUAL);
        saved.setFirstName("Anita");
        saved.setLastName("Patel");
        saved.setKycStatus(KycStatus.PENDING);
        saved.setRiskRating(RiskRating.LOW);

        when(customerRepository.save(any(Customer.class))).thenReturn(saved);

        var req = new CustomerService.CreateCustomerCommand(
                CustomerType.INDIVIDUAL,
                "Anita",
                null,
                "Patel",
                null,
                LocalDate.of(1990, 5, 20),
                "TAX-12345",
                "NID-67890",
                "anita@example.com",
                "+1-555-0101",
                "100 Main St",
                null,
                "Springfield",
                "97477",
                "USA",
                1L);

        Customer customer = customerService.createCustomer(req);

        assertThat(customer.getId()).isEqualTo(101L);
        assertThat(customer.getCifNumber()).startsWith("CIF-IND-");
        assertThat(customer.getKycStatus()).isEqualTo(KycStatus.PENDING);
    }

    @Test
    @DisplayName("Should reject customer onboarding if name is blacklisted")
    void testBlacklistRejection() {
        when(blacklistRepository.findActiveByEntityName("Viktor Bout"))
                .thenReturn(Optional.of(new com.atm.cbs.customer.domain.Blacklist("Viktor Bout", "Arms trafficking")));

        var req = new CustomerService.CreateCustomerCommand(
                CustomerType.INDIVIDUAL,
                "Viktor",
                null,
                "Bout",
                null,
                LocalDate.of(1967, 1, 13),
                "TAX-99999",
                "NID-99999",
                "viktor@example.com",
                "+1-555-9999",
                "Unknown St",
                null,
                "Moscow",
                "101000",
                "RUS",
                1L);

        assertThatThrownBy(() -> customerService.createCustomer(req))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Blacklisted individual or entity");
    }
}
