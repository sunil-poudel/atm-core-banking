package com.atm.cbs.identity.security;

public record CurrentUserContext(Long userId, String username, Long branchId, String branchCode, String role) {}
