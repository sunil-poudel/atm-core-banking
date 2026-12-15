package com.atm.cbs.batch;

import static org.assertj.core.api.Assertions.assertThat;

import com.atm.cbs.batch.domain.EodBatchRun;
import com.atm.cbs.batch.domain.EodBatchStatus;
import com.atm.cbs.batch.service.DayRollService;
import com.atm.cbs.batch.service.EodOrchestratorService;
import com.atm.cbs.common.time.BusinessDateProvider;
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
class EodPipelineIntegrationTest {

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
    private EodOrchestratorService orchestratorService;

    @Autowired
    private DayRollService dayRollService;

    @Autowired
    private BusinessDateProvider businessDateProvider;

    @Test
    @DisplayName("End-of-Day 12-step pipeline executes successfully on real testcontainer database")
    void testEodPipelineRunsSuccessfully() {
        LocalDate businessDate = businessDateProvider.getBusinessDate();

        EodBatchRun run = orchestratorService.startOrResumeBatchRun(businessDate, "INTEGRATION_TEST");

        assertThat(run).isNotNull();
        assertThat(run.getStatus()).isEqualTo(EodBatchStatus.COMPLETED);
        assertThat(run.getCompletedAt()).isNotNull();
    }
}
