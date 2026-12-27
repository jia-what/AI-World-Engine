package com.aiworldengine.shared.security;

import com.aiworldengine.modules.user.application.AccountAccess;
import com.aiworldengine.modules.user.infrastructure.UserMapper;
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
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter
extends OncePerRequestFilter {
    private final JwtTokenService jwtTokenService;
    private final AccountAccess accounts;

    public JwtAuthenticationFilter(JwtTokenService jwtTokenService, AccountAccess accounts) {
        this.jwtTokenService = jwtTokenService;
        this.accounts = accounts;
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
                // A token stays valid for a day, so a disabled account or an old password has to be stopped here.
                // Tokens from before there were versions count as the first one.
                Integer version = claims.get("ver", Integer.class);
                UserMapper.Access access = this.accounts.of(userId);
                if (access == null || !"active".equals(access.status())
                        || access.tokenVersion() != (version == null ? 0 : version)) {
                    throw new IllegalStateException("Token is no longer accepted");
                }
                AuthUserPrincipal principal = new AuthUserPrincipal(userId, username, role, "", true);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken((Object)principal, null, principal.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication((Authentication)authentication);
            }
            catch (DataAccessException unavailable) {
                // Not a login problem: answering 401 here would sign every user out during a database outage.
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"success\":false,\"data\":null,\"error\":{\"code\":\"SERVICE_UNAVAILABLE\","
                        + "\"message\":\"服务暂时不可用，请稍后重试\"}}");
                return;
            }
            catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter((ServletRequest)request, (ServletResponse)response);
    }
}

