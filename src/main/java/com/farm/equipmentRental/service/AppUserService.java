package com.farm.equipmentRental.service;

import com.farm.equipmentRental.dto.UserRegistrationRequest;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.User;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.ConflictException;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.exception.ResourceNotFoundException;
import com.farm.equipmentRental.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AppUserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse registerUser(UserRegistrationRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("Email is already registered: " + request.getEmail());
        }

        String normalizedPhone = request.getPhone().trim();
        if (userRepository.existsByPhone(normalizedPhone)) {
            throw new ConflictException("Phone number is already registered: " + request.getPhone());
        }

        if (request.getRole() == UserRole.ADMIN) {
            throw new ForbiddenOperationException("Registration as ADMIN is not permitted");
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(normalizedPhone);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole() != null ? request.getRole() : UserRole.FARMER);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        user.setVillage(request.getVillage() != null ? request.getVillage().trim() : null);
        user.setDistrict(request.getDistrict() != null ? request.getDistrict().trim() : null);
        user.setState(request.getState() != null ? request.getState().trim() : null);
        user.setPostalCode(request.getPostalCode() != null ? request.getPostalCode().trim() : null);
        user.setEnabled(true);

        User savedUser = userRepository.save(user);
        return UserResponse.fromEntity(savedUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        return UserResponse.fromEntity(user);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResourceNotFoundException("Email must not be empty");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        return UserResponse.fromEntity(user);
    }
}
