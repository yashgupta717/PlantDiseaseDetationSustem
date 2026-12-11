package com.plant.farmeraiassistent.service;

import com.plant.farmeraiassistent.dto.RegisterRequest;
import com.plant.farmeraiassistent.entity.User;
import com.plant.farmeraiassistent.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(RegisterRequest request) {

        if (request.getName() == null || request.getName().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null
                || request.getPassword().length() < 6) {
            throw new RuntimeException(
                    "Name, email and a password of at least 6 characters are required");
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        String encodedPassword =
                passwordEncoder.encode(request.getPassword());

        User user = new User(
                request.getName(),
                request.getEmail(),
                encodedPassword
        );

        return userRepository.save(user);
    }
    public User getUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));
    }

    public User updateProfile(
            String currentEmail,
            String name,
            String newEmail) {

        User user = userRepository.findByEmail(currentEmail)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        if (!currentEmail.equals(newEmail)
                && userRepository.existsByEmail(newEmail)) {

            throw new RuntimeException("Email already registered");
        }

        user.setName(name);
        user.setEmail(newEmail);

        return userRepository.save(user);
    }
}