package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.AuthResponse;
import com.farm.equipmentRental.dto.LoginRequest;
import com.farm.equipmentRental.dto.SessionResponse;
import com.farm.equipmentRental.dto.UserRegistrationRequest;
import com.farm.equipmentRental.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return ResponseEntity.ok(authService.login(request, httpRequest, httpResponse));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody UserRegistrationRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        AuthResponse response = authService.register(request, httpRequest, httpResponse);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        return ResponseEntity.ok(authService.refresh(httpRequest, httpResponse));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        authService.logout(httpRequest, httpResponse);
        return ResponseEntity.ok(Map.of("message", "Signed out successfully"));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<Map<String, String>> logoutAll(HttpServletResponse httpResponse) {
        authService.logoutAll(httpResponse);
        return ResponseEntity.ok(Map.of("message", "Signed out from all active sessions"));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.getCurrentAuth(httpRequest));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<SessionResponse>> getActiveSessions(HttpServletRequest httpRequest) {
        return ResponseEntity.ok(authService.getActiveSessions(httpRequest));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Map<String, String>> revokeSession(
            @PathVariable String sessionId,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        authService.revokeSession(sessionId, httpRequest, httpResponse);
        return ResponseEntity.ok(Map.of("message", "Session revoked"));
    }
}
