package com.atm.cbs.common.time;

import java.time.Instant;
import java.time.LocalDate;

public interface BusinessDateProvider {

    LocalDate getBusinessDate();

    LocalDate getPreviousBusinessDate();

    String getSystemStatus();

    Instant getUtcInstant();
}
