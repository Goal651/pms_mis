package com.ne.backend.config;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Lightweight security principal stored in the SecurityContext.
 * Populated from JWT claims — no DB round-trip on every request.
 */
@Getter
@AllArgsConstructor
public class JwtPrincipal {
    private final Long   userId;
    private final String email;
    private final String role;
}
