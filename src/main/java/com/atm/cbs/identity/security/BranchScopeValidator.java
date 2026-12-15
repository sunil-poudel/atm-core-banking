package com.atm.cbs.identity.security;

import com.atm.cbs.common.exception.BankingException;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class BranchScopeValidator {

    private static final Set<String> ENTERPRISE_ROLES =
            Set.of("ROLE_OPERATIONS", "ROLE_FINANCE", "ROLE_COMPLIANCE_OFFICER", "ROLE_AUDITOR", "ROLE_ADMIN");

    public void validateBranchAccess(CurrentUserContext user, Long requestedBranchId) {
        if (user == null) {
            throw new BranchScopeException("Unauthenticated access attempt", HttpStatus.UNAUTHORIZED);
        }

        if (ENTERPRISE_ROLES.contains(user.role())) {
            return; // Global enterprise roles have cross-branch visibility
        }

        if (user.branchId() == null || !user.branchId().equals(requestedBranchId)) {
            throw new BranchScopeException(
                    String.format(
                            "Branch access denied: User %s (Branch %d) cannot access Branch %d",
                            user.username(), user.branchId(), requestedBranchId),
                    HttpStatus.FORBIDDEN);
        }
    }

    private static class BranchScopeException extends BankingException {
        public BranchScopeException(String message, HttpStatus status) {
            super("ERR_FORBIDDEN_BRANCH_SCOPE", "Branch Access Denied", message, status);
        }
    }
}
