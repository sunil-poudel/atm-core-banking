package com.atm.cbs.interest.domain;

public record InterestCapitalizationResult(
        Long accountId, long grossInterest, long tdsAmount, long netInterest, String journalBatchReference) {}
