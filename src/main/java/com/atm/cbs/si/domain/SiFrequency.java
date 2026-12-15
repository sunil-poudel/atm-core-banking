package com.atm.cbs.si.domain;

import java.time.LocalDate;

public enum SiFrequency {
    DAILY {
        @Override
        public LocalDate nextDate(LocalDate current) {
            return current.plusDays(1);
        }
    },
    WEEKLY {
        @Override
        public LocalDate nextDate(LocalDate current) {
            return current.plusWeeks(1);
        }
    },
    MONTHLY {
        @Override
        public LocalDate nextDate(LocalDate current) {
            return current.plusMonths(1);
        }
    },
    QUARTERLY {
        @Override
        public LocalDate nextDate(LocalDate current) {
            return current.plusMonths(3);
        }
    };

    public abstract LocalDate nextDate(LocalDate current);
}
