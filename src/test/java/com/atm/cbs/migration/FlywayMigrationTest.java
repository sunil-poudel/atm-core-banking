package com.atm.cbs.migration;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class FlywayMigrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("atm_core_banking_test")
            .withUsername("test_user")
            .withPassword("test_password");

    @BeforeAll
    static void startContainer() {
        postgres.start();
    }

    @AfterAll
    static void stopContainer() {
        postgres.stop();
    }

    @Test
    @DisplayName("Verify all 17 Flyway migrations execute cleanly and all tables are present")
    void verifyAllFlywayMigrationsExecuteCleanly() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();

        flyway.clean();
        var migrationResult = flyway.migrate();

        assertThat(migrationResult.migrationsExecuted)
                .as("All 17 migrations must be executed successfully")
                .isEqualTo(17);

        MigrationInfo[] appliedMigrations = flyway.info().applied();
        assertThat(appliedMigrations).hasSize(17);

        // Verify key tables exist in database metadata
        try (Connection connection =
                DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            DatabaseMetaData metaData = connection.getMetaData();
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = metaData.getTables(null, "public", "%", new String[] {"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME"));
                }
            }

            assertThat(tables)
                    .contains(
                            "system_business_date",
                            "branch",
                            "vault",
                            "till",
                            "holiday_calendar",
                            "role",
                            "staff_user",
                            "staff_user_role",
                            "refresh_token",
                            "audit_log",
                            "customer",
                            "kyc_document",
                            "customer_relationship",
                            "blacklist",
                            "gl_account",
                            "product",
                            "rate_version",
                            "interest_slab",
                            "account",
                            "maker_checker_request",
                            "journal_batch",
                            "journal_entry",
                            "posting_leg",
                            "idempotency_record",
                            "amount_hold",
                            "lien",
                            "channel_limit",
                            "cheque_book",
                            "cheque_leaf",
                            "fixed_deposit",
                            "recurring_deposit",
                            "rd_instalment_schedule",
                            "standing_instruction",
                            "si_execution_log",
                            "fee_schedule",
                            "fee_waiver_request",
                            "eod_batch_run",
                            "eod_step_execution",
                            "account_balance_daily_snapshot",
                            "clearing_batch",
                            "interbank_transfer",
                            "aml_alert",
                            "aml_case",
                            "ctr_record",
                            "outbox_event",
                            "dev_notification",
                            "reconciliation_run",
                            "recon_discrepancy");
        }
    }
}
