package com.cuotababb.dto.auth;

import java.util.UUID;

public record MeResponse(
        UUID id,
        String name,
        String email,
        String role,
        TenantInfo tenant
) {
    public record TenantInfo(
            UUID id,
            String name,
            String slug,
            boolean isDemo
    ) {
    }
}