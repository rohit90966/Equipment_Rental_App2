package com.farm.equipmentRental.security;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    private String secret;
    private long accessExpirationMs = 900_000L;     // 15 minutes
    private long refreshExpirationMs = 604_800_000L; // 7 days
    private String accessCookieName = "terra_access_token";
    private String refreshCookieName = "terra_refresh_token";
    private boolean cookieSecure = false;
    private String cookieSameSite = "Lax";
}
