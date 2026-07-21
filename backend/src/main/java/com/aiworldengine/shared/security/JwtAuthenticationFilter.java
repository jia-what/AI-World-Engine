package com.aiworldengine.shared.security;

import com.aiworldengine.shared.security.AuthUserPrincipal;
import com.aiworldengine.shared.security.JwtTokenService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter
extends OncePerRequestFilter {
    private final JwtTokenService jwtTokenService;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService) {
        this.jwtTokenService = jwtTokenService;
    }

    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                Claims claims = this.jwtTokenService.parse(token);
                Long userId = ((Number)claims.get("uid", Number.class)).longValue();
                String username = (String)claims.get("username", String.class);
                String role = (String)claims.get("role", String.class);
                AuthUserPrincipal principal = new AuthUserPrincipal(userId, username, role, "", true);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken((Object)principal, null, principal.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication((Authentication)authentication);
            }
            catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter((ServletRequest)request, (ServletResponse)response);
    }
}

