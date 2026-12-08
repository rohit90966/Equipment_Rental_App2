package com.farm.equipmentRental.controller;

import com.farm.equipmentRental.dto.UserRegistrationRequest;
import com.farm.equipmentRental.dto.UserResponse;
import com.farm.equipmentRental.entity.enums.UserRole;
import com.farm.equipmentRental.exception.ForbiddenOperationException;
import com.farm.equipmentRental.service.AppUserService;
import com.farm.equipmentRental.service.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class AppUserController {

    private final AppUserService appUserService;
    private final CurrentUserService currentUserService;

    public AppUserController(AppUserService appUserService, CurrentUserService currentUserService) {
        this.appUserService = appUserService;
        this.currentUserService = currentUserService;
    }

    /** Public registration endpoint — no authentication required. */
    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(@Valid @RequestBody UserRegistrationRequest request) {
        UserResponse response = appUserService.registerUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/users/{id} — Returns user details.
     * Only the user themselves or an ADMIN may view another user's details.
     */
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        var currentUser = currentUserService.getCurrentUser();
        if (!currentUser.getId().equals(id) && currentUser.getRole() != UserRole.ADMIN) {
            throw new ForbiddenOperationException("You are not authorized to view this user's details.");
        }
        UserResponse response = appUserService.getUserById(id);
        return ResponseEntity.ok(response);
    }

    /**
     * GET /api/users — List all users.
     * ADMIN only — do not expose the full user list to ordinary users.
     * Use /api/admin/users for paginated admin access.
     */
    @GetMapping
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        var currentUser = currentUserService.getCurrentUser();
        if (currentUser.getRole() != UserRole.ADMIN) {
            throw new ForbiddenOperationException("Only administrators may list all users.");
        }
        List<UserResponse> users = appUserService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    /**
     * GET /api/users/email/{email} — Fetch user by email.
     * Used by the frontend login flow: the authenticated user fetches their own profile.
     * Only the user themselves (or ADMIN) may query by email to prevent user enumeration.
     */
    @GetMapping("/email/{email}")
    public ResponseEntity<UserResponse> getUserByEmail(@PathVariable String email) {
        var currentUser = currentUserService.getCurrentUser();
        boolean isSelf = currentUser.getEmail().equalsIgnoreCase(email.trim());
        if (!isSelf && currentUser.getRole() != UserRole.ADMIN) {
            throw new ForbiddenOperationException("You are not authorized to view this user's details.");
        }
        UserResponse response = appUserService.getUserByEmail(email);
        return ResponseEntity.ok(response);
    }
}
