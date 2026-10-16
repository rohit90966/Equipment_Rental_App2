package com.farm.equipmentRental.service;

import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.UserRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Resolves the currently authenticated user from SecurityContextHolder.
     * Rejects missing, unauthenticated, or anonymous principals.
     * Looks up and returns the persisted User entity from UserRepository using the authenticated email.
     *
     * @return the persisted User entity
     * @throws AuthenticationCredentialsNotFoundException if no valid authenticated user is present
     * @throws ResourceNotFoundException if the user is not found in the database
     */
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AuthenticationCredentialsNotFoundException("User is not authenticated");
        }

        String email = authentication.getName();
        if (email == null || email.isBlank()) {
            throw new AuthenticationCredentialsNotFoundException("Authenticated principal has no valid identifier");
        }

        return userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found in database: " + email));
    }
}
