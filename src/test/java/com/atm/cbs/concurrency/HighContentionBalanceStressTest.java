package com.atm.cbs.concurrency;

import static org.assertj.core.api.Assertions.assertThat;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.domain.OperatingMode;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.domain.CustomerType;
import com.atm.cbs.customer.domain.KycStatus;
import com.atm.cbs.customer.domain.RiskRating;
import com.atm.cbs.customer.repository.CustomerRepository;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.organization.repository.BranchRepository;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.PostingLeg;
import com.atm.cbs.posting.repository.PostingLegRepository;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.product.repository.ProductRepository;
import com.atm.cbs.transfer.service.TransferService;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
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
class HighContentionBalanceStressTest {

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
    private TransferService transferService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PostingLegRepository postingLegRepository;

    @Test
    @DisplayName(
            "20 concurrent threads running bi-directional transfers: zero deadlocks and exact balance conservation")
    void testConcurrentBiDirectionalTransfers() throws InterruptedException {
        Branch branch = branchRepository.save(new Branch(
                "BR-STRESS", "Stress Branch", "123 Main St", "Metropolis", "10001", "555-0199", "br@cbs.local"));

        Customer customer = new Customer();
        customer.setCifNumber("CIF-STRESS-001");
        customer.setCustomerType(CustomerType.INDIVIDUAL);
        customer.setFirstName("Alice");
        customer.setLastName("Stress");
        customer.setDateOfBirthOrInc(LocalDate.of(1990, 1, 1));
        customer.setTaxIdentifier("TAX-STRESS-99");
        customer.setNationalIdNumber("NAT-STRESS-99");
        customer.setEmail("alice.stress@cbs.local");
        customer.setPhoneNumber("555-0199");
        customer.setAddressLine1("123 Main St");
        customer.setCity("Metropolis");
        customer.setPostalCode("10001");
        customer.setCountryCode("USA");
        customer.setHomeBranchId(branch.getId());
        customer.setKycStatus(KycStatus.VERIFIED);
        customer.setRiskRating(RiskRating.LOW);
        customer = customerRepository.save(customer);

        Product product = new Product();
        product.setProductCode("SB-STR");
        product.setProductName("Stress Savings");
        product.setProductType(ProductType.SAVINGS);
        product.setCurrency("USD");
        product.setGlControlAccountNumber("201001");
        product = productRepository.save(product);

        // Account A with $10,000 (1,000,000 minor units)
        Account accA = new Account(
                "ACC-STR-001", customer, product, branch, "USD", AccountStatus.ACTIVE, OperatingMode.SINGLE, null, 0L);
        accA.setLedgerBalance(1_000_000L);
        accA = accountRepository.save(accA);

        // Account B with $10,000 (1,000,000 minor units)
        Account accB = new Account(
                "ACC-STR-002", customer, product, branch, "USD", AccountStatus.ACTIVE, OperatingMode.SINGLE, null, 0L);
        accB.setLedgerBalance(1_000_000L);
        accB = accountRepository.save(accB);

        final Long accountAId = accA.getId();
        final Long accountBId = accB.getId();
        final long initialTotalMoney = accA.getLedgerBalance() + accB.getLedgerBalance(); // 2,000,000L

        int threadCount = 20;
        int transfersPerDirection = 30; // 30 A->B and 30 B->A = 60 concurrent transfers total
        int totalTransfers = transfersPerDirection * 2;

        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(totalTransfers);

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < totalTransfers; i++) {
            final boolean aToB = (i % 2 == 0);
            executor.submit(() -> {
                try {
                    startLatch.await();
                    Long src = aToB ? accountAId : accountBId;
                    Long dst = aToB ? accountBId : accountAId;
                    transferService.internalTransfer(src, dst, 1000L, "Stress transfer", "TELLER", "stress.bot");
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completedInTime = doneLatch.await(45, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completedInTime)
                .as("Stress test transfers must complete within 45s without deadlocking")
                .isTrue();
        assertThat(failureCount.get())
                .as("Zero transfers should fail with deterministic locking")
                .isZero();
        assertThat(successCount.get()).isEqualTo(totalTransfers);

        // Balance Conservation Verification
        Account refreshedA = accountRepository.findById(accountAId).orElseThrow();
        Account refreshedB = accountRepository.findById(accountBId).orElseThrow();

        long finalTotalMoney = refreshedA.getLedgerBalance() + refreshedB.getLedgerBalance();
        assertThat(finalTotalMoney)
                .as("Total money in system must be strictly conserved: initial == final")
                .isEqualTo(initialTotalMoney);

        // Double-entry GL Leg balance check
        List<PostingLeg> allLegs = postingLegRepository.findAll();
        long sumDebits = allLegs.stream()
                .filter(l -> l.getDirection() == DebitCredit.DEBIT)
                .mapToLong(PostingLeg::getAmount)
                .sum();
        long sumCredits = allLegs.stream()
                .filter(l -> l.getDirection() == DebitCredit.CREDIT)
                .mapToLong(PostingLeg::getAmount)
                .sum();
        assertThat(sumDebits)
                .as("General ledger debits must strictly equal credits")
                .isEqualTo(sumCredits);
    }
}
