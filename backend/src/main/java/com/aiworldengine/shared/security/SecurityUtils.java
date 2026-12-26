package com.aiworldengine.shared.security;

import com.aiworldengine.shared.security.AuthUserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    /** For pages that are open to everybody: null while nobody is signed in. */
    public static Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthUserPrincipal user ? user.getUserId() : null;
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

