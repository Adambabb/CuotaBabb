package com.cuotababb.dto.auth;

import java.util.UUID;

import com.cuotababb.entity.Tenant;
import com.cuotababb.entity.User;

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

    public static MeResponse from(User user) {
        Tenant tenant = user.getTenant();

        return new MeResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().name(),
                new TenantInfo(
                        tenant.getId(),
                        tenant.getName(),
                        tenant.getSlug(),
                        tenant.isDemo()
                )
        );
    }
}