package com.farm.equipmentRental;

import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.security.JwtProperties;
import com.farm.equipmentRental.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtProperties properties;
    private JwtService jwtService;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        properties = new JwtProperties();
        properties.setSecret(Base64.getEncoder().encodeToString(
                "super-secret-test-signing-key-with-at-least-32-bytes".getBytes()));
        properties.setAccessExpirationMs(60_000L);
        properties.setRefreshExpirationMs(300_000L);

        jwtService = new JwtService(properties);

        sampleUser = new User();
        sampleUser.setId(42L);
        sampleUser.setEmail("farmer@terra.com");
        sampleUser.setRole(UserRole.FARMER);
        sampleUser.setEnabled(true);
    }

    @Test
    void generateAndValidateAccessToken_Success() {
        String token = jwtService.generateAccessToken(sampleUser, "session-123");

        assertTrue(jwtService.isValidAccessToken(token));
        assertFalse(jwtService.isValidRefreshToken(token));

        Claims claims = jwtService.parseClaims(token);
        assertEquals("farmer@terra.com", jwtService.extractEmail(claims));
        assertEquals("session-123", jwtService.extractSessionId(claims));
        assertEquals("FARMER", claims.get(JwtService.CLAIM_ROLE, String.class));
        assertEquals(42L, claims.get(JwtService.CLAIM_USER_ID, Long.class));
    }

    @Test
    void generateAndValidateRefreshToken_Success() {
        String token = jwtService.generateRefreshToken(sampleUser, "session-456");

        assertTrue(jwtService.isValidRefreshToken(token));
        assertFalse(jwtService.isValidAccessToken(token));
        assertEquals("session-456", jwtService.extractSessionId(jwtService.parseClaims(token)));
    }

    @Test
    void expiredToken_IsRejected() {
        properties.setAccessExpirationMs(-1_000L);
        JwtService expiredJwtService = new JwtService(properties);

        String expiredToken = expiredJwtService.generateAccessToken(sampleUser, "session-789");

        assertFalse(jwtService.isValidAccessToken(expiredToken));
    }

    @Test
    void tamperedToken_IsRejected() {
        String token = jwtService.generateAccessToken(sampleUser, "session-123");
        String tampered = token.substring(0, token.length() - 4) + "abcd";

        assertFalse(jwtService.isValidAccessToken(tampered));
    }

    @Test
    void hashToken_ProducesDeterministicSha256Hex() {
        String hash1 = jwtService.hashToken("sample-refresh-token");
        String hash2 = jwtService.hashToken("sample-refresh-token");
        String hash3 = jwtService.hashToken("different-refresh-token");

        assertEquals(64, hash1.length());
        assertEquals(hash1, hash2);
        assertNotEquals(hash1, hash3);
    }
}
