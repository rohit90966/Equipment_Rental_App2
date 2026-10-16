package com.farm.equipmentRental;

import com.farm.equipmentRental.dto.UserRegistrationRequest;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.UserRepository;
import com.farm.equipmentRental.service.AppUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AppUserService appUserService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId(1L);
        sampleUser.setFullName("Ramesh Kumar");
        sampleUser.setEmail("ramesh@example.com");
        sampleUser.setPhone("9876543210");
        sampleUser.setPasswordHash("hashed_pw");
        sampleUser.setRole(UserRole.FARMER);
        sampleUser.setEnabled(true);
        sampleUser.setCreatedAt(LocalDateTime.now());
        sampleUser.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void registerUser_Success() {
        UserRegistrationRequest request = UserRegistrationRequest.builder()
                .fullName("Ramesh Kumar")
                .email("ramesh@example.com")
                .phone("9876543210")
                .password("secret123")
                .role(UserRole.FARMER)
                .build();

        when(userRepository.existsByEmail("ramesh@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9876543210")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed_pw");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);

        UserResponse response = appUserService.registerUser(request);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("ramesh@example.com", response.getEmail());
        assertEquals(UserRole.FARMER, response.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_AdminRole_ThrowsForbidden() {
        UserRegistrationRequest request = UserRegistrationRequest.builder()
                .fullName("Hacker Admin")
                .email("hacker@example.com")
                .phone("9999999999")
                .password("secret123")
                .role(UserRole.ADMIN)
                .build();

        when(userRepository.existsByEmail("hacker@example.com")).thenReturn(false);
        when(userRepository.existsByPhone("9999999999")).thenReturn(false);

        assertThrows(ForbiddenOperationException.class, () -> appUserService.registerUser(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_DuplicateEmail_ThrowsConflict() {
        UserRegistrationRequest request = UserRegistrationRequest.builder()
                .fullName("Ramesh Kumar")
                .email("ramesh@example.com")
                .phone("9876543210")
                .password("secret123")
                .build();

        when(userRepository.existsByEmail("ramesh@example.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> appUserService.registerUser(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void getUserById_NotFound_ThrowsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> appUserService.getUserById(99L));
    }
}
