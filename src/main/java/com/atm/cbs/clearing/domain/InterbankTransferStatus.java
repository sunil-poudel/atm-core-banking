package com.atm.cbs.clearing.domain;

public enum InterbankTransferStatus {
    INITIATED,
    PENDING_CLEARING,
    SETTLED,
    RETURNED,
    REJECTED
}
