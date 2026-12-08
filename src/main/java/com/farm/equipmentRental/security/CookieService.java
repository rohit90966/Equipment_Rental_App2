package com.farm.equipmentRental.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Service
public class CookieService {

    private final JwtProperties jwtProperties;

    public CookieService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public void addAuthCookies(HttpServletResponse response, String accessToken, String refreshToken) {
        ResponseCookie accessCookie = buildCookie(
                jwtProperties.getAccessCookieName(),
                accessToken,
                "/",
                Duration.ofMillis(jwtProperties.getAccessExpirationMs())
        );
        ResponseCookie refreshCookie = buildCookie(
                jwtProperties.getRefreshCookieName(),
                refreshToken,
                "/api/auth",
                Duration.ofMillis(jwtProperties.getRefreshExpirationMs())
        );
        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }

    public void clearAuthCookies(HttpServletResponse response) {
        ResponseCookie accessCookie = buildCookie(
                jwtProperties.getAccessCookieName(),
                "",
                "/",
                Duration.ZERO
        );
        ResponseCookie refreshCookie = buildCookie(
                jwtProperties.getRefreshCookieName(),
                "",
                "/api/auth",
                Duration.ZERO
        );
        response.addHeader(HttpHeaders.SET_COOKIE, accessCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
    }

    public Optional<String> extractAccessTokenCookie(HttpServletRequest request) {
        return extractCookieValue(request, jwtProperties.getAccessCookieName());
    }

    public Optional<String> extractRefreshTokenCookie(HttpServletRequest request) {
        return extractCookieValue(request, jwtProperties.getRefreshCookieName());
    }

    public Optional<String> extractCookieValue(HttpServletRequest request, String cookieName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || cookieName == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return Optional.of(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    private ResponseCookie buildCookie(String name, String value, String path, Duration maxAge) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(jwtProperties.isCookieSecure())
                .sameSite(jwtProperties.getCookieSameSite())
                .path(path)
                .maxAge(maxAge)
                .build();
    }
}
