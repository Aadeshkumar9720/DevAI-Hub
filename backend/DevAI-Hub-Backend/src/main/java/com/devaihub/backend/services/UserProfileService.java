package com.devaihub.backend.services;

import com.devaihub.backend.dto.UserProfileResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.devaihub.backend.dto.UpdateUserProfileRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.devaihub.backend.dto.ChangePasswordRequest;

@Service
public class UserProfileService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserProfileService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String email = authentication.getName();

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );

        return new UserProfileResponse(user);
    }
    @Transactional
    public UserProfileResponse updateMyProfile(
            UpdateUserProfileRequest request
    ) {
        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String currentEmail = authentication.getName();

        User user = userRepository
                .findByEmail(currentEmail)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        if (request.getName() != null &&
                !request.getName().isBlank()) {
            user.setName(request.getName());
        }

        if (request.getEmail() != null &&
                !request.getEmail().isBlank() &&
                !request.getEmail().equalsIgnoreCase(user.getEmail())) {

            userRepository
                    .findByEmail(request.getEmail())
                    .ifPresent(existingUser -> {
                        throw new IllegalArgumentException(
                                "Email already in use"
                        );
                    });

            user.setEmail(request.getEmail());
        }

        userRepository.save(user);

        return new UserProfileResponse(user);
    }
    @Transactional
    public void changePassword(
            ChangePasswordRequest request
    ) {
        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        String email = authentication.getName();

        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found")
                );

        if (!passwordEncoder.matches(
                request.getCurrentPassword(),
                user.getPassword()
        )) {
            throw new RuntimeException(
                    "Current password is incorrect"
            );
        }

        if (request.getNewPassword() == null ||
                request.getNewPassword().isBlank()) {
            throw new RuntimeException(
                    "New password cannot be empty"
            );
        }

        if (request.getNewPassword().length() < 6) {
            throw new RuntimeException(
                    "New password must be at least 6 characters"
            );
        }

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );

        userRepository.save(user);
    }
}