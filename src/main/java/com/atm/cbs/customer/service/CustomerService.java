package com.atm.cbs.customer.service;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.CustomerType;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.domain.RiskRating;
import com.atm.cbs.customer.repository.BlacklistRepository;
import com.atm.cbs.customer.repository.CustomerRepository;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BlacklistRepository blacklistRepository;

    public CustomerService(CustomerRepository customerRepository, BlacklistRepository blacklistRepository) {
        this.customerRepository = customerRepository;
        this.blacklistRepository = blacklistRepository;
    }

    @Transactional
    public Customer createCustomer(CreateCustomerCommand cmd) {
        String fullName = cmd.customerType == CustomerType.BUSINESS
                ? cmd.businessLegalName
                : (cmd.firstName + " " + (cmd.lastName != null ? cmd.lastName : "")).trim();

        // 1. Blacklist check
        blacklistRepository.findActiveByEntityName(fullName).ifPresent(b -> {
            throw new BlacklistException(
                    "Blacklisted individual or entity: " + b.getEntityName() + " (" + b.getReason() + ")");
        });

        // 2. Synthesize CIF number: CIF-IND-YYYYMMDD-XXXXX
        String typePrefix = cmd.customerType.name().substring(0, 3);
        String dateStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        int randomSuffix = ThreadLocalRandom.current().nextInt(10000, 99999);
        String cifNumber = String.format("CIF-%s-%s-%d", typePrefix, dateStr, randomSuffix);

        Customer customer = new Customer();
        customer.setCifNumber(cifNumber);
        customer.setCustomerType(cmd.customerType);
        customer.setFirstName(cmd.firstName);
        customer.setMiddleName(cmd.middleName);
        customer.setLastName(cmd.lastName);
        customer.setBusinessLegalName(cmd.businessLegalName);
        customer.setDateOfBirthOrInc(cmd.dateOfBirthOrInc);
        customer.setTaxIdentifier(cmd.taxIdentifier);
        customer.setNationalIdNumber(cmd.nationalIdNumber);
        customer.setEmail(cmd.email);
        customer.setPhoneNumber(cmd.phoneNumber);
        customer.setAddressLine1(cmd.addressLine1);
        customer.setAddressLine2(cmd.addressLine2);
        customer.setCity(cmd.city);
        customer.setPostalCode(cmd.postalCode);
        customer.setCountryCode(cmd.countryCode != null ? cmd.countryCode : "USA");
        customer.setHomeBranchId(cmd.homeBranchId);
        customer.setKycStatus(KycStatus.PENDING);
        customer.setRiskRating(RiskRating.LOW);

        return customerRepository.save(customer);
    }

    public Customer getCustomerById(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Customer", id));
    }

    public Customer getCustomerByCif(String cifNumber) {
        return customerRepository
                .findByCifNumber(cifNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", cifNumber));
    }

    public List<Customer> searchCustomers(String query) {
        return customerRepository.searchCustomers(query);
    }

    public record CreateCustomerCommand(
            CustomerType customerType,
            String firstName,
            String middleName,
            String lastName,
            String businessLegalName,
            LocalDate dateOfBirthOrInc,
            String taxIdentifier,
            String nationalIdNumber,
            String email,
            String phoneNumber,
            String addressLine1,
            String addressLine2,
            String city,
            String postalCode,
            String countryCode,
            Long homeBranchId) {}

    private static class BlacklistException extends BankingException {
        public BlacklistException(String message) {
            super("ERR_BLACKLIST_HIT", "Blacklist Restriction", message, HttpStatus.FORBIDDEN);
        }
    }
}
