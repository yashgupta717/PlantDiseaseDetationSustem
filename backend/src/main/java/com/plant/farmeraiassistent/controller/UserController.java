package com.plant.farmeraiassistent.controller;

import com.plant.farmeraiassistent.dto.ProfileUpdateRequest;
import com.plant.farmeraiassistent.dto.UserResponse;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.service.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile(
            Authentication authentication) {

        String email = authentication.getName();

        User user = authService.getUserByEmail(email);

        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail()
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/profile")
    public ResponseEntity<?> updateProfile(
            @RequestBody ProfileUpdateRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        try {
            String currentEmail = authentication.getName();

            User user = authService.updateProfile(
                    currentEmail,
                    request.getName(),
                    request.getEmail()
            );

            // The session principal is the email: refresh it after a change,
            // otherwise every later request would fail with "User not found".
            if (!currentEmail.equals(user.getEmail())) {
                SecurityContext context =
                        SecurityContextHolder.createEmptyContext();
                context.setAuthentication(
                        new UsernamePasswordAuthenticationToken(
                                user.getEmail(),
                                null,
                                authentication.getAuthorities()));
                SecurityContextHolder.setContext(context);
                httpRequest.getSession(true).setAttribute(
                        HttpSessionSecurityContextRepository
                                .SPRING_SECURITY_CONTEXT_KEY,
                        context);
            }

            UserResponse response = new UserResponse(
                    user.getId(),
                    user.getName(),
                    user.getEmail()
            );

            return ResponseEntity.ok(response);

        } catch (RuntimeException e) {
            return ResponseEntity.badRequest()
                    .body(e.getMessage());
        }
    }
}