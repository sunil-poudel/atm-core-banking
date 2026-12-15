package com.atm.cbs.posting.domain;

public enum DebitCredit {
    DEBIT,
    CREDIT;

    public DebitCredit inverse() {
        return this == DEBIT ? CREDIT : DEBIT;
    }
}
