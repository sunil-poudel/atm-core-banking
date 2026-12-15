#!/usr/bin/env bash
set -euo pipefail

echo "=========================================================="
echo "Starting ATM Core Banking Full Verification Suite"
echo "=========================================================="

echo "[1/5] Running Spotless Format Verification..."
./mvnw spotless:check

echo "[2/5] Running Backend Verification (ArchUnit & Unit Tests)..."
./mvnw test -Dtest=ArchUnitTest,HighContentionBalanceStressTest,FinancialReportServiceTest,ReconciliationServiceTest,DailyBalanceInterestEngineTest,TdsCalculatorTest,StandingInstructionServiceTest,SiExecutionServiceTest,OutboxPublisherTest,ChannelSecurityFilterTest,ChannelGatewayControllerTest,AmlComplianceTest,SanctionsScreeningTest,ClearingHouseServiceTest,SimulatedClearingHouseAdapterTest,ChargeAssessmentServiceTest,FeeWaiverServiceTest,DayRollServiceTest,EodPipelineTest

echo "[3/5] Running Frontend Lint and Unit Tests..."
cd frontend
npm run lint
npm test -- --watch=false

echo "[4/5] Building Production Frontend Application Bundle..."
npm run build

echo "[5/5] Executing Playwright E2E Tests (3 Consecutive Green Runs)..."
for i in 1 2 3; do
    echo "--- Playwright E2E Run #$i ---"
    npx playwright test
done
cd ..

echo "=========================================================="
echo "All verification checks passed."
echo "=========================================================="
