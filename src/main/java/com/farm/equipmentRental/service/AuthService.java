package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.AuthResponse;
import com.farm.equipmentRental.dto.LoginRequest;
import com.farm.equipmentRental.dto.SessionResponse;
import com.farm.equipmentRental.dto.UserRegistrationRequest;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.UserSession;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.UserRepository;
import com.farm.equipmentRental.repository.UserSessionRepository;
import com.farm.equipmentRental.security.CookieService;
import com.farm.equipmentRental.security.JwtAuthenticationFilter;
import com.farm.equipmentRental.security.JwtProperties;
import com.farm.equipmentRental.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final UserSessionRepository userSessionRepository;
    private final AppUserService appUserService;
    private final CurrentUserService currentUserService;
    private final JwtService jwtService;
    private final CookieService cookieService;
    private final JwtProperties jwtProperties;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            UserSessionRepository userSessionRepository,
            AppUserService appUserService,
            CurrentUserService currentUserService,
            JwtService jwtService,
            CookieService cookieService,
            JwtProperties jwtProperties) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.userSessionRepository = userSessionRepository;
        this.appUserService = appUserService;
        this.currentUserService = currentUserService;
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public AuthResponse login(
            LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String normalizedEmail = request.getEmail().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + normalizedEmail));

        return createSessionAndIssueCookies(user, httpRequest, httpResponse, "Signed in successfully");
    }

    @Transactional
    public AuthResponse register(
            UserRegistrationRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        UserResponse created = appUserService.registerUser(request);
        User user = userRepository.findById(created.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Registered user not found"));

        return createSessionAndIssueCookies(user, httpRequest, httpResponse, "Account registered and signed in");
    }

    @Transactional
    public AuthResponse refresh(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        String refreshToken = cookieService.extractRefreshTokenCookie(httpRequest).orElse(null);
        if (refreshToken == null || !jwtService.isValidRefreshToken(refreshToken)) {
            cookieService.clearAuthCookies(httpResponse);
            throw new InsufficientAuthenticationException("Refresh token is missing or invalid");
        }

        Claims claims = jwtService.parseClaims(refreshToken);
        String sessionId = jwtService.extractSessionId(claims);
        String tokenHash = jwtService.hashToken(refreshToken);
        LocalDateTime now = LocalDateTime.now();

        Optional<UserSession> sessionOpt = userSessionRepository.findByIdAndRevokedFalse(sessionId);
        if (sessionOpt.isEmpty()) {
            cookieService.clearAuthCookies(httpResponse);
            throw new InsufficientAuthenticationException("Session has been revoked or does not exist");
        }

        UserSession session = sessionOpt.get();
        if (!session.isActiveAt(now)) {
            session.setRevoked(true);
            userSessionRepository.save(session);
            cookieService.clearAuthCookies(httpResponse);
            throw new InsufficientAuthenticationException("Session has expired. Please sign in again.");
        }

        // Refresh token reuse detection: if hash mismatches, revoke session immediately
        if (!tokenHash.equals(session.getRefreshTokenHash())) {
            session.setRevoked(true);
            userSessionRepository.save(session);
            cookieService.clearAuthCookies(httpResponse);
            throw new InsufficientAuthenticationException("Refresh token is no longer valid");
        }

        User user = session.getUser();
        if (!user.isEnabled()) {
            session.setRevoked(true);
            userSessionRepository.save(session);
            cookieService.clearAuthCookies(httpResponse);
            throw new InsufficientAuthenticationException("User account is disabled");
        }

        String newAccessToken = jwtService.generateAccessToken(user, session.getId());
        String newRefreshToken = jwtService.generateRefreshToken(user, session.getId());
        LocalDateTime newExpiresAt = now.plus(Duration.ofMillis(jwtProperties.getRefreshExpirationMs()));

        session.setRefreshTokenHash(jwtService.hashToken(newRefreshToken));
        session.setLastAccessedAt(now);
        session.setExpiresAt(newExpiresAt);
        userSessionRepository.save(session);

        cookieService.addAuthCookies(httpResponse, newAccessToken, newRefreshToken);

        return buildAuthResponse(user, session.getId(), newExpiresAt, "Session refreshed");
    }

    @Transactional
    public void logout(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        resolveSessionIdFromRequest(httpRequest).ifPresent(sessionId ->
                userSessionRepository.findByIdAndRevokedFalse(sessionId).ifPresent(session -> {
                    session.setRevoked(true);
                    userSessionRepository.save(session);
                })
        );
        cookieService.clearAuthCookies(httpResponse);
        SecurityContextHolder.clearContext();
    }

    @Transactional
    public void logoutAll(HttpServletResponse httpResponse) {
        User currentUser = currentUserService.getCurrentUser();
        userSessionRepository.revokeAllActiveByUserId(currentUser.getId());
        cookieService.clearAuthCookies(httpResponse);
        SecurityContextHolder.clearContext();
    }

    @Transactional(readOnly = true)
    public AuthResponse getCurrentAuth(HttpServletRequest httpRequest) {
        User currentUser = currentUserService.getCurrentUser();
        String sessionId = resolveSessionIdFromRequest(httpRequest).orElse(null);
        LocalDateTime sessionExpiresAt = null;
        if (sessionId != null) {
            sessionExpiresAt = userSessionRepository.findByIdAndRevokedFalse(sessionId)
                    .map(UserSession::getExpiresAt)
                    .orElse(null);
        }
        return buildAuthResponse(currentUser, sessionId, sessionExpiresAt, "Session active");
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessions(HttpServletRequest httpRequest) {
        User currentUser = currentUserService.getCurrentUser();
        String currentSessionId = resolveSessionIdFromRequest(httpRequest).orElse(null);
        return userSessionRepository
                .findByUserIdAndRevokedFalseAndExpiresAtAfterOrderByLastAccessedAtDesc(
                        currentUser.getId(), LocalDateTime.now())
                .stream()
                .map(session -> SessionResponse.fromEntity(session, currentSessionId))
                .toList();
    }

    @Transactional
    public void revokeSession(
            String sessionId,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        User currentUser = currentUserService.getCurrentUser();
        int updated = userSessionRepository.revokeByIdAndUserId(sessionId, currentUser.getId());
        if (updated == 0) {
            throw new ResourceNotFoundException("Active session not found: " + sessionId);
        }
        String currentSessionId = resolveSessionIdFromRequest(httpRequest).orElse(null);
        if (sessionId.equals(currentSessionId)) {
            cookieService.clearAuthCookies(httpResponse);
            SecurityContextHolder.clearContext();
        }
    }

    private AuthResponse createSessionAndIssueCookies(
            User user,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            String message) {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plus(Duration.ofMillis(jwtProperties.getRefreshExpirationMs()));
        String sessionId = UUID.randomUUID().toString();

        String accessToken = jwtService.generateAccessToken(user, sessionId);
        String refreshToken = jwtService.generateRefreshToken(user, sessionId);

        UserSession session = new UserSession();
        session.setId(sessionId);
        session.setUser(user);
        session.setRefreshTokenHash(jwtService.hashToken(refreshToken));
        session.setIpAddress(extractClientIp(httpRequest));
        session.setUserAgent(truncate(httpRequest.getHeader("User-Agent"), 500));
        session.setRevoked(false);
        session.setCreatedAt(now);
        session.setLastAccessedAt(now);
        session.setExpiresAt(expiresAt);
        userSessionRepository.save(session);

        cookieService.addAuthCookies(httpResponse, accessToken, refreshToken);

        return buildAuthResponse(user, sessionId, expiresAt, message);
    }

    private AuthResponse buildAuthResponse(
            User user,
            String sessionId,
            LocalDateTime sessionExpiresAt,
            String message) {

        return AuthResponse.builder()
                .authenticated(true)
                .sessionId(sessionId)
                .accessTokenExpiresInMs(jwtProperties.getAccessExpirationMs())
                .sessionExpiresAt(sessionExpiresAt)
                .message(message)
                .user(UserResponse.fromEntity(user))
                .build();
    }

    private Optional<String> resolveSessionIdFromRequest(HttpServletRequest request) {
        Object attr = request.getAttribute(JwtAuthenticationFilter.CURRENT_SESSION_ID_ATTR);
        if (attr instanceof String sid && !sid.isBlank()) {
            return Optional.of(sid);
        }
        Optional<String> refreshCookie = cookieService.extractRefreshTokenCookie(request);
        if (refreshCookie.isPresent()) {
            Optional<String> sid = extractSessionIdQuietly(refreshCookie.get());
            if (sid.isPresent()) {
                return sid;
            }
        }
        Optional<String> accessCookie = cookieService.extractAccessTokenCookie(request);
        if (accessCookie.isPresent()) {
            return extractSessionIdQuietly(accessCookie.get());
        }
        return Optional.empty();
    }

    private Optional<String> extractSessionIdQuietly(String token) {
        try {
            Claims claims = jwtService.parseClaims(token);
            return Optional.ofNullable(jwtService.extractSessionId(claims));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return truncate(forwarded.split(",")[0].trim(), 64);
        }
        return truncate(request.getRemoteAddr(), 64);
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
