package com.farm.equipmentRental.security;

import com.farm.equipmentRental.entity.UserSession;
import com.farm.equipmentRental.repository.UserSessionRepository;
import com.farm.equipmentRental.service.CustomUserDetailsService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    public static final String CURRENT_SESSION_ID_ATTR = "CURRENT_SESSION_ID";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final CookieService cookieService;
    private final CustomUserDetailsService userDetailsService;
    private final UserSessionRepository userSessionRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            CookieService cookieService,
            CustomUserDetailsService userDetailsService,
            UserSessionRepository userSessionRepository) {
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.userDetailsService = userDetailsService;
        this.userSessionRepository = userSessionRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        try {
            Optional<String> tokenOpt = resolveAccessToken(request);
            if (tokenOpt.isPresent() && SecurityContextHolder.getContext().getAuthentication() == null) {
                authenticateToken(tokenOpt.get(), request);
            }
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            // Leave SecurityContext unauthenticated so public routes succeed and protected routes return 401
            log.debug("JWT authentication skipped: {}", ex.getMessage());
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateToken(String token, HttpServletRequest request) {
        if (!jwtService.isValidAccessToken(token)) {
            return;
        }

        Claims claims = jwtService.parseClaims(token);
        String email = jwtService.extractEmail(claims);
        String sessionId = jwtService.extractSessionId(claims);
        if (email == null || sessionId == null) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        Optional<UserSession> sessionOpt = userSessionRepository.findByIdAndRevokedFalse(sessionId);
        if (sessionOpt.isEmpty() || !sessionOpt.get().isActiveAt(now)) {
            return;
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(email);
        if (!userDetails.isEnabled()) {
            return;
        }

        UserSession session = sessionOpt.get();
        if (session.getLastAccessedAt().isBefore(now.minusMinutes(1))) {
            session.setLastAccessedAt(now);
            userSessionRepository.save(session);
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        request.setAttribute(CURRENT_SESSION_ID_ATTR, sessionId);
    }

    public Optional<String> resolveAccessToken(HttpServletRequest request) {
        Optional<String> cookieToken = cookieService.extractAccessTokenCookie(request);
        if (cookieToken.isPresent()) {
            return cookieToken;
        }
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String bearer = authHeader.substring(BEARER_PREFIX.length()).trim();
            if (!bearer.isEmpty()) {
                return Optional.of(bearer);
            }
        }
        return Optional.empty();
    }
}
