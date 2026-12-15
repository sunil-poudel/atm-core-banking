package com.atm.cbs.compliance.service;

import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class SanctionsScreeningService {

    public record SanctionsEntry(String id, String fullName, String category, String listSource) {}

    public record ScreeningResult(boolean matched, double similarityScore, String matchedEntity, String listSource) {}

    private final List<SanctionsEntry> sanctionsList = new ArrayList<>();

    public SanctionsScreeningService() {
        // Initialize default blocked entities per international standards (OFAC / UN)
        sanctionsList.add(new SanctionsEntry("OFAC-001", "VIKTOR BOUT", "BLOCKED_INDIVIDUAL", "OFAC_SDN"));
        sanctionsList.add(new SanctionsEntry("OFAC-002", "OSAMA BIN LADEN", "TERRORIST", "UN_CONSOLIDATED"));
        sanctionsList.add(new SanctionsEntry("OFAC-003", "ILICH RAMIREZ SANCHEZ", "TERRORIST", "EU_SANCTIONS"));
        sanctionsList.add(new SanctionsEntry("OFAC-004", "SEMYON MOGILEVICH", "TRANSNATIONAL_CRIME", "FBI_TOP_TEN"));
        sanctionsList.add(new SanctionsEntry("OFAC-005", "DAWOOD IBRAHIM", "GLOBAL_TERRORIST", "UN_CONSOLIDATED"));
    }

    public synchronized void addSanctionsEntry(String id, String fullName, String category, String listSource) {
        sanctionsList.add(new SanctionsEntry(id, fullName.toUpperCase().trim(), category, listSource));
    }

    public ScreeningResult screenCustomer(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return new ScreeningResult(false, 0.0, null, null);
        }

        String normalizedQuery = normalize(fullName);
        double highestScore = 0.0;
        SanctionsEntry bestMatch = null;

        for (SanctionsEntry entry : sanctionsList) {
            String normalizedTarget = normalize(entry.fullName());
            double score = computeSimilarity(normalizedQuery, normalizedTarget);

            if (score > highestScore) {
                highestScore = score;
                bestMatch = entry;
            }
        }

        boolean isMatch = highestScore >= 0.85;
        return new ScreeningResult(
                isMatch,
                Math.round(highestScore * 1000.0) / 1000.0,
                bestMatch != null ? bestMatch.fullName() : null,
                bestMatch != null ? bestMatch.listSource() : null);
    }

    public double computeSimilarity(String s1, String s2) {
        if (s1.equals(s2)) {
            return 1.0;
        }
        if (s1.isEmpty() || s2.isEmpty()) {
            return 0.0;
        }

        // 1. Direct normalized Levenshtein similarity
        double directSim = levenshteinSimilarity(s1, s2);

        // 2. Token-level subset similarity (e.g. "Viktor Ivanov Bout" containing "Viktor Bout")
        double tokenSim = tokenSubsetSimilarity(s1, s2);

        return Math.max(directSim, tokenSim);
    }

    public double levenshteinSimilarity(String s1, String s2) {
        int dist = levenshteinDistance(s1, s2);
        int maxLen = Math.max(s1.length(), s2.length());
        if (maxLen == 0) {
            return 1.0;
        }
        return 1.0 - ((double) dist / maxLen);
    }

    private double tokenSubsetSimilarity(String s1, String s2) {
        List<String> t1 = Arrays.asList(s1.split("\\s+"));
        List<String> t2 = Arrays.asList(s2.split("\\s+"));

        List<String> smaller = t1.size() <= t2.size() ? t1 : t2;
        List<String> larger = t1.size() <= t2.size() ? t2 : t1;

        int matchedTokens = 0;
        for (String sm : smaller) {
            for (String lg : larger) {
                if (levenshteinSimilarity(sm, lg) >= 0.85) {
                    matchedTokens++;
                    break;
                }
            }
        }

        if (smaller.isEmpty()) {
            return 0.0;
        }
        return (double) matchedTokens / smaller.size();
    }

    public int levenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= s2.length(); j++) {
            dp[0][j] = j;
        }

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        dp[i - 1][j] + 1, // deletion
                        Math.min(
                                dp[i][j - 1] + 1, // insertion
                                dp[i - 1][j - 1] + cost)); // substitution
            }
        }

        return dp[s1.length()][s2.length()];
    }

    private String normalize(String s) {
        return s.toUpperCase()
                .replaceAll("[^A-Z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
