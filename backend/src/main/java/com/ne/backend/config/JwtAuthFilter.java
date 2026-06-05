package com.ne.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT authentication filter.
 *
 * Reads the role directly from the JWT claim — no DB lookup on every request.
 * The token already carries: subject (email), role, userId, issued-at, expiry.
 * Spring Security uses the role claim to enforce @PreAuthorize annotations.
 *
 * The principal stored in the SecurityContext is the user's email (String).
 * Services that need the full User entity fetch it from the DB using that email.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        if (!jwtUtil.validateToken(token)) {
            log.warn("Invalid or expired JWT token for request: {}", request.getRequestURI());
            filterChain.doFilter(request, response);
            return;
        }

        // Read identity directly from JWT — no DB query
        String email  = jwtUtil.extractEmail(token);
        String role   = jwtUtil.extractRole(token);
        Long   userId = jwtUtil.extractUserId(token);

        if (email != null && role != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            // Build a lightweight principal carrying email + userId
            JwtPrincipal principal = new JwtPrincipal(userId, email, role);

            UsernamePasswordAuthenticationToken auth =
                    new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            List.of(new SimpleGrantedAuthority(role))
                    );
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);

            log.debug("Authenticated [{}] with role [{}]", email, role);
        }

        filterChain.doFilter(request, response);
    }
}
