package com.farm.equipmentRental;

import com.farm.equipmentRental.config.SecurityConfig;
import com.farm.equipmentRental.controller.AdminController;
import com.farm.equipmentRental.controller.AuthController;
import com.farm.equipmentRental.dto.LoginRequest;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.UserSession;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.GlobalExceptionHandler;
import com.farm.equipmentRental.repository.UserRepository;
import com.farm.equipmentRental.repository.UserSessionRepository;
import com.farm.equipmentRental.security.CookieService;
import com.farm.equipmentRental.security.JwtAuthenticationFilter;
import com.farm.equipmentRental.security.JwtProperties;
import com.farm.equipmentRental.security.JwtService;
import com.farm.equipmentRental.security.RestAccessDeniedHandler;
import com.farm.equipmentRental.security.RestAuthenticationEntryPoint;
import com.farm.equipmentRental.service.AdminService;
import com.farm.equipmentRental.service.AppUserService;
import com.farm.equipmentRental.service.AuthService;
import com.farm.equipmentRental.service.CurrentUserService;
import com.farm.equipmentRental.service.CustomUserDetailsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, AdminController.class})
@Import({
        SecurityConfig.class,
        GlobalExceptionHandler.class,
        JwtProperties.class,
        JwtService.class,
        CookieService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        AuthService.class,
        CurrentUserService.class,
        CustomUserDetailsService.class
})
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private UserSessionRepository userSessionRepository;

    @MockitoBean
    private AppUserService appUserService;

    @MockitoBean
    private AdminService adminService;

    private User farmerUser;

    @BeforeEach
    void setUp() {
        farmerUser = new User();
        farmerUser.setId(10L);
        farmerUser.setFullName("Ramesh Kumar");
        farmerUser.setEmail("farmer@terra.com");
        farmerUser.setPhone("9876543210");
        farmerUser.setPasswordHash(passwordEncoder.encode("Farmer@123"));
        farmerUser.setRole(UserRole.FARMER);
        farmerUser.setEnabled(true);
    }

    @Test
    void login_SetsHttpOnlyJwtAndRefreshCookiesAndCreatesSession() throws Exception {
        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.save(any(UserSession.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginRequest request = new LoginRequest("farmer@terra.com", "Farmer@123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("User-Agent", "JUnit-Test-Client")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.sessionId").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("farmer@terra.com"))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("terra_access_token="))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("HttpOnly"))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("terra_refresh_token="))))
                .andReturn();

        List<String> setCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        List<String> authCookies = setCookies.stream()
                .filter(c -> c.startsWith("terra_access_token=") || c.startsWith("terra_refresh_token="))
                .toList();
        assertEquals(2, authCookies.size());
        assertTrue(authCookies.stream().allMatch(c -> c.contains("HttpOnly") && c.contains("SameSite=Lax")));
        verify(userSessionRepository).save(any(UserSession.class));
    }

    @Test
    void protectedEndpoint_WithoutToken_Returns401JsonWithoutBasicChallenge() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.WWW_AUTHENTICATE))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required. Please sign in to continue."));
    }

    @Test
    void protectedEndpoint_WithValidAccessCookieAndActiveSession_Returns200AndXsrfCookie() throws Exception {
        String sessionId = "sess-active-1";
        UserSession session = buildActiveSession(sessionId, farmerUser, "dummy-hash");
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);

        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("terra_access_token", accessToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(jsonPath("$.user.email").value("farmer@terra.com"))
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void protectedEndpoint_WithBearerToken_Returns200() throws Exception {
        String sessionId = "sess-bearer-1";
        UserSession session = buildActiveSession(sessionId, farmerUser, "dummy-hash");
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);

        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId));
    }

    @Test
    void protectedEndpoint_WhenSessionRevoked_Returns401() throws Exception {
        String sessionId = "sess-revoked";
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);

        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("terra_access_token", accessToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminEndpoint_AsFarmer_Returns403Json() throws Exception {
        String sessionId = "sess-farmer-1";
        UserSession session = buildActiveSession(sessionId, farmerUser, "dummy-hash");
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);

        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));
        when(adminService.getDashboardStats()).thenReturn(Map.of());

        mockMvc.perform(get("/api/admin/stats")
                        .cookie(new Cookie("terra_access_token", accessToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void refresh_RotatesRefreshTokenAndIssuesNewCookies() throws Exception {
        String sessionId = "sess-refresh-1";
        String oldRefresh = jwtService.generateRefreshToken(farmerUser, sessionId);
        String oldHash = jwtService.hashToken(oldRefresh);
        UserSession session = buildActiveSession(sessionId, farmerUser, oldHash);

        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));
        when(userSessionRepository.save(any(UserSession.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("terra_refresh_token", oldRefresh)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.sessionId").value(sessionId))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("terra_access_token="))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("terra_refresh_token="))));

        assertNotEquals(oldHash, session.getRefreshTokenHash());
    }

    @Test
    void logout_RevokesSessionAndClearsCookies() throws Exception {
        String sessionId = "sess-logout-1";
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);
        UserSession session = buildActiveSession(sessionId, farmerUser, "dummy-hash");

        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));
        when(userSessionRepository.save(any(UserSession.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("terra_access_token", accessToken)))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("Max-Age=0"))));

        assertTrue(session.isRevoked());
    }

    @Test
    void cookieAuthenticatedMutation_RequiresCsrfTokenAndSucceedsWhenProvided() throws Exception {
        String sessionId = "sess-csrf-1";
        String accessToken = jwtService.generateAccessToken(farmerUser, sessionId);
        UserSession session = buildActiveSession(sessionId, farmerUser, "dummy-hash");

        when(userRepository.findByEmail("farmer@terra.com")).thenReturn(Optional.of(farmerUser));
        when(userSessionRepository.findByIdAndRevokedFalse(sessionId)).thenReturn(Optional.of(session));
        when(userSessionRepository.revokeAllActiveByUserId(farmerUser.getId())).thenReturn(1);

        // First fetch XSRF-TOKEN cookie via GET /api/auth/me
        MvcResult meResult = mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("terra_access_token", accessToken)))
                .andExpect(status().isOk())
                .andReturn();
        Cookie xsrfCookie = meResult.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(xsrfCookie);

        // Missing X-XSRF-TOKEN header -> 403 Forbidden
        mockMvc.perform(post("/api/auth/logout-all")
                        .cookie(new Cookie("terra_access_token", accessToken), xsrfCookie))
                .andExpect(status().isForbidden());

        // Matching X-XSRF-TOKEN header -> 200 OK
        mockMvc.perform(post("/api/auth/logout-all")
                        .cookie(new Cookie("terra_access_token", accessToken), xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(containsString("Max-Age=0"))));
    }

    private UserSession buildActiveSession(String id, User user, String refreshHash) {
        UserSession session = new UserSession();
        session.setId(id);
        session.setUser(user);
        session.setRefreshTokenHash(refreshHash);
        session.setRevoked(false);
        session.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        session.setLastAccessedAt(LocalDateTime.now());
        session.setExpiresAt(LocalDateTime.now().plusDays(7));
        return session;
    }
}
