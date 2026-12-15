package com.atm.cbs.identity.security;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atm.cbs.common.exception.BankingException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class BranchScopeTest {

    private final BranchScopeValidator validator = new BranchScopeValidator();

    @Test
    @DisplayName("Should permit staff access when requested branch matches assigned branch")
    void testMatchingBranch() {
        CurrentUserContext user = new CurrentUserContext(1L, "priya.teller", 101L, "BR001", "ROLE_TELLER");
        assertThatNoException().isThrownBy(() -> validator.validateBranchAccess(user, 101L));
    }

    @Test
    @DisplayName("Should reject staff access when attempting operation on different branch")
    void testCrossBranchRejection() {
        CurrentUserContext user = new CurrentUserContext(1L, "priya.teller", 101L, "BR001", "ROLE_TELLER");
        assertThatThrownBy(() -> validator.validateBranchAccess(user, 102L))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("Branch access denied");
    }

    @Test
    @DisplayName("Should permit enterprise operations and auditors across all branches")
    void testEnterpriseRolesBypassBranchScoping() {
        CurrentUserContext ops = new CurrentUserContext(2L, "elena.ops", 1L, "HQ001", "ROLE_OPERATIONS");
        CurrentUserContext auditor = new CurrentUserContext(3L, "rachel.auditor", 1L, "HQ001", "ROLE_AUDITOR");

        assertThatNoException().isThrownBy(() -> validator.validateBranchAccess(ops, 105L));
        assertThatNoException().isThrownBy(() -> validator.validateBranchAccess(auditor, 105L));
    }
}
