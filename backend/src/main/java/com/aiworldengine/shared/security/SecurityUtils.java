package com.aiworldengine.shared.security;

import com.aiworldengine.shared.security.AuthUserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static AuthUserPrincipal currentUser() {
        Object object;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !((object = authentication.getPrincipal()) instanceof AuthUserPrincipal)) {
            throw new IllegalStateException("Unauthenticated");
        }
        AuthUserPrincipal principal = (AuthUserPrincipal)object;
        return principal;
    }
}

