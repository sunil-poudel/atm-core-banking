#!/usr/bin/env bash
set -euo pipefail

echo "=========================================================="
echo "Seeding ATM Core Banking Demo Master & Transactional Data..."
echo "=========================================================="
BASE_URL="http://localhost:8080/api/v1"

# 1. Admin Login
TOKEN=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"admin.alex","password":"AdminPassword123!","totpCode":"123456"}' \
  | grep -o '"accessToken":"[^"]*' | cut -d'"' -f4 || echo "")

if [ -n "$TOKEN" ]; then
    echo "Admin Token Acquired."

    # 2. Seed Branches BR001
    curl -s -X POST "$BASE_URL/admin/branches" \
      -H "Authorization: Bearer $TOKEN" \
      -H "Content-Type: application/json" \
      -d '{"branchCode":"BR001","branchName":"Downtown Metro Branch","addressLine1":"100 Main St","city":"Metro City","postalCode":"10001","countryCode":"USA","phoneNumber":"+1-555-0100","email":"metro@cbs.local"}' || true

    # 3. Seed Products: Savings Standard
    curl -s -X POST "$BASE_URL/products" \
      -H "Authorization: Bearer $TOKEN" \
      -H "Content-Type: application/json" \
      -d '{"productCode":"SAVINGS_STANDARD","productName":"Standard Savings Deposit","productType":"SAVINGS","currency":"USD","glControlAccountNumber":"201001","interestExpenseGlNumber":"501001","interestPayableGlNumber":"202001","dayCountConvention":"ACTUAL_365","compoundingFrequency":"MONTHLY","minimumBalance":5000,"dormancyDays":730,"isOverdraftAllowed":false,"tdsRatePercentage":10.00}' || true
fi

echo "Demo Data Seeding Script Completed."
