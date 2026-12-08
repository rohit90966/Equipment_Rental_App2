package com.farm.equipmentRental.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthResponse {

    private boolean authenticated;
    private String sessionId;
    private long accessTokenExpiresInMs;
    private LocalDateTime sessionExpiresAt;
    private String message;
    private UserResponse user;
}
