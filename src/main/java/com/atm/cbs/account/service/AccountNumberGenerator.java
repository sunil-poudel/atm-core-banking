package com.atm.cbs.account.service;

import org.springframework.stereotype.Component;

@Component
public class AccountNumberGenerator {

    public String generate(String branchCode, String productCode, Long sequenceNumber) {
        String cleanBranch = branchCode.replaceAll("\\D", "");
        if (cleanBranch.isEmpty()) {
            cleanBranch = "100";
        }
        long branchNum = Long.parseLong(cleanBranch);
        String branchPart = String.format("%03d", branchNum % 1000);

        String cleanProduct = productCode.replaceAll("\\D", "");
        if (cleanProduct.isEmpty()) {
            cleanProduct = "10";
        }
        long productNum = Long.parseLong(cleanProduct);
        String productPart = String.format("%02d", productNum % 100);

        String serialPart = String.format("%06d", sequenceNumber % 1_000_000);

        String payload = branchPart + productPart + serialPart;
        int checkDigit = calculateLuhnCheckDigit(payload);
        return payload + checkDigit;
    }

    public boolean isValidLuhn(String number) {
        if (number == null || number.length() < 2 || !number.matches("\\d+")) {
            return false;
        }

        int sum = 0;
        boolean alternate = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(number.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        return (sum % 10 == 0);
    }

    private int calculateLuhnCheckDigit(String payload) {
        int sum = 0;
        boolean alternate = true;
        for (int i = payload.length() - 1; i >= 0; i--) {
            int n = Integer.parseInt(payload.substring(i, i + 1));
            if (alternate) {
                n *= 2;
                if (n > 9) {
                    n = (n % 10) + 1;
                }
            }
            sum += n;
            alternate = !alternate;
        }
        return (10 - (sum % 10)) % 10;
    }
}
