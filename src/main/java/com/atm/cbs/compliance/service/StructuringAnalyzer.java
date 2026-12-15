package com.atm.cbs.compliance.service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class StructuringAnalyzer {

    public static final long STRUCTURING_MIN_AMOUNT = 800_000L; // $8,000.00
    public static final long STRUCTURING_MAX_AMOUNT = 999_900L; // $9,999.00
    public static final Duration SLIDING_WINDOW = Duration.ofHours(72);

    public record CashTxRecord(Long amountMinorUnits, Instant timestamp) {}

    private final Map<Long, List<CashTxRecord>> customerHistory = new ConcurrentHashMap<>();

    public synchronized boolean recordAndCheckStructuring(Long customerId, Long amount, Instant timestamp) {
        if (amount < STRUCTURING_MIN_AMOUNT || amount > STRUCTURING_MAX_AMOUNT) {
            return false;
        }

        Instant cutoff = timestamp.minus(SLIDING_WINDOW);
        List<CashTxRecord> history = customerHistory.computeIfAbsent(customerId, k -> new ArrayList<>());

        // Purge records older than 72 hours
        history.removeIf(tx -> tx.timestamp().isBefore(cutoff));

        // Add current transaction
        history.add(new CashTxRecord(amount, timestamp));

        // Trigger structuring alert if 2 or more transactions in 72-hour window
        return history.size() >= 2;
    }

    public List<CashTxRecord> getRecentHistory(Long customerId) {
        return customerHistory.getOrDefault(customerId, List.of());
    }

    public void clearHistory() {
        customerHistory.clear();
    }
}
