package com.farm.equipmentRental;

import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.UserRepository;
import com.farm.equipmentRental.service.CurrentUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserService currentUserService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUser_Authenticated_ReturnsUser() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "farmer@example.com",
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_FARMER"))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        User user = new User();
        user.setId(5L);
        user.setEmail("farmer@example.com");

        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(user));

        User result = currentUserService.getCurrentUser();

        assertNotNull(result);
        assertEquals(5L, result.getId());
        assertEquals("farmer@example.com", result.getEmail());
    }

    @Test
    void getCurrentUser_NoAuthentication_ThrowsException() {
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> currentUserService.getCurrentUser());
    }

    @Test
    void getCurrentUser_Anonymous_ThrowsException() {
        AnonymousAuthenticationToken auth = new AnonymousAuthenticationToken(
                "key",
                "anonymousUser",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> currentUserService.getCurrentUser());
    }

    @Test
    void getCurrentUser_UserNotFoundInDb_ThrowsResourceNotFoundException() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "ghost@example.com",
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_FARMER"))
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> currentUserService.getCurrentUser());
    }
}
