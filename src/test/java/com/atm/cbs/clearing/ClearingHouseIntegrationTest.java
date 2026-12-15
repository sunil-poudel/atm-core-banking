package com.atm.cbs.clearing;

import static org.assertj.core.api.Assertions.assertThat;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.domain.OperatingMode;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.clearing.domain.*;
import com.atm.cbs.clearing.service.ClearingHouseService;
import com.atm.cbs.clearing.service.SimulatedClearingHouseAdapter;
import com.atm.cbs.common.time.BusinessDateProvider;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.CustomerType;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.domain.RiskRating;
import com.atm.cbs.customer.repository.CustomerRepository;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.organization.repository.BranchRepository;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.product.repository.ProductRepository;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class ClearingHouseIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("atm_core_banking_test")
            .withUsername("test_user")
            .withPassword("test_password");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired
    private ClearingHouseService clearingHouseService;

    @Autowired
    private SimulatedClearingHouseAdapter adapter;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BusinessDateProvider businessDateProvider;

    @Test
    @DisplayName("Complete end-to-end interbank clearing cycle: Outward transfer -> Batch -> Settle -> Inward transfer")
    void testEndToEndInterbankClearing() {
        LocalDate businessDate = businessDateProvider.getBusinessDate();

        Branch branch = branchRepository.findAll().stream().findFirst().orElseGet(() -> {
            Branch b = new Branch(
                    "BR-101", "Main Branch", "123 Main St", "Metropolis", "10001", "555-0199", "br@cbs.local");
            return branchRepository.save(b);
        });

        Customer sender = new Customer();
        sender.setCifNumber("CUST-CLR-01");
        sender.setCustomerType(CustomerType.INDIVIDUAL);
        sender.setFirstName("Alice");
        sender.setLastName("Sender");
        sender.setDateOfBirthOrInc(LocalDate.of(1990, 1, 1));
        sender.setTaxIdentifier("TAX-CLR-01");
        sender.setNationalIdNumber("NAT-CLR-01");
        sender.setEmail("alice.clr@example.com");
        sender.setPhoneNumber("+1234567801");
        sender.setAddressLine1("100 First St");
        sender.setCity("Metropolis");
        sender.setPostalCode("10001");
        sender.setCountryCode("USA");
        sender.setKycStatus(KycStatus.VERIFIED);
        sender.setRiskRating(RiskRating.LOW);
        sender.setHomeBranchId(branch.getId());
        sender = customerRepository.save(sender);

        Customer recipient = new Customer();
        recipient.setCifNumber("CUST-CLR-02");
        recipient.setCustomerType(CustomerType.INDIVIDUAL);
        recipient.setFirstName("Bob");
        recipient.setLastName("Recipient");
        recipient.setDateOfBirthOrInc(LocalDate.of(1992, 2, 2));
        recipient.setTaxIdentifier("TAX-CLR-02");
        recipient.setNationalIdNumber("NAT-CLR-02");
        recipient.setEmail("bob.clr@example.com");
        recipient.setPhoneNumber("+1234567802");
        recipient.setAddressLine1("200 Second St");
        recipient.setCity("Metropolis");
        recipient.setPostalCode("10001");
        recipient.setCountryCode("USA");
        recipient.setKycStatus(KycStatus.VERIFIED);
        recipient.setRiskRating(RiskRating.LOW);
        recipient.setHomeBranchId(branch.getId());
        recipient = customerRepository.save(recipient);

        Product product = productRepository.findAll().stream().findFirst().orElseGet(() -> {
            Product p = new Product();
            p.setProductCode("SAV-CLR");
            p.setProductName("Clearing Savings");
            p.setProductType(ProductType.SAVINGS);
            p.setCurrency("USD");
            p.setGlControlAccountNumber("201001");
            return productRepository.save(p);
        });

        Account senderAccount = new Account(
                "001-SAV-990001-1", sender, product, branch, "USD", AccountStatus.ACTIVE, OperatingMode.SINGLE, 0L, 0L);
        senderAccount.setLedgerBalance(500_000L); // $5,000.00
        senderAccount = accountRepository.save(senderAccount);

        Account recipientAccount = new Account(
                "001-SAV-990002-2",
                recipient,
                product,
                branch,
                "USD",
                AccountStatus.ACTIVE,
                OperatingMode.SINGLE,
                0L,
                0L);
        recipientAccount.setLedgerBalance(100_000L); // $1,000.00
        recipientAccount = accountRepository.save(recipientAccount);

        // 1. Initiate outward transfer of $1,000.00 (100,000 minor units)
        InterbankTransfer outward = clearingHouseService.initiateOutwardTransfer(
                senderAccount.getId(),
                "EXT-BANK-ACC-888",
                "External Beneficiary",
                "FED-WIRE-ROUTING-01",
                100_000L,
                "USD",
                businessDate);

        assertThat(outward.getStatus()).isEqualTo(InterbankTransferStatus.INITIATED);

        Account updatedSender =
                accountRepository.findById(senderAccount.getId()).orElseThrow();
        assertThat(updatedSender.getLedgerBalance()).isEqualTo(400_000L); // $4,000.00

        // 2. Create clearing batch
        ClearingBatch batch = clearingHouseService.createOutwardClearingBatch(ClearingCycle.NEFT_HOURLY, businessDate);
        assertThat(batch.getStatus()).isEqualTo(ClearingBatchStatus.TRANSMITTED);
        assertThat(batch.getTotalAmount()).isGreaterThanOrEqualTo(100_000L);

        // 3. Export batch
        SimulatedClearingHouseAdapter.AchFileExport export = adapter.exportBatchToAchFormat(batch.getId());
        assertThat(export.records()).isNotEmpty();

        // 4. Settle batch
        ClearingBatch settledBatch = clearingHouseService.settleOutwardBatch(batch.getId(), businessDate);
        assertThat(settledBatch.getStatus()).isEqualTo(ClearingBatchStatus.SETTLED);

        // 5. Inward transfer simulation: credit recipient account with $250.00 (25,000 minor units)
        InterbankTransfer inward = clearingHouseService.processInwardTransfer(
                "INWARD-ACH-TX-777",
                recipientAccount.getAccountNumber(),
                "Bob Recipient",
                "EXT-ROUTING-99",
                25_000L,
                "USD",
                businessDate);

        assertThat(inward.getStatus()).isEqualTo(InterbankTransferStatus.SETTLED);

        Account updatedRecipient =
                accountRepository.findById(recipientAccount.getId()).orElseThrow();
        assertThat(updatedRecipient.getLedgerBalance()).isEqualTo(125_000L); // $1,250.00
    }
}
