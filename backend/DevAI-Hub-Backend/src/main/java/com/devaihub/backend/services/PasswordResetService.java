package com.devaihub.backend.services;

import com.devaihub.backend.dto.ResetPasswordRequest;
import com.devaihub.backend.entity.PasswordResetToken;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.PasswordResetTokenRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public void createResetToken(String email) {

        User user = userRepository.findByEmail(email).orElse(null);

        /*
         * Do not reveal whether an email address is registered.
         */
        if (user == null) {
            return;
        }

        /*
         * Invalidate previous unused tokens for this user.
         */
        passwordResetTokenRepository.findAll()
                .stream()
                .filter(token ->
                        token.getUser().getId().equals(user.getId())
                                && !token.isUsed()
                )
                .forEach(token -> {
                    token.setUsed(true);
                    passwordResetTokenRepository.save(token);
                });

        /*
         * Generate secure reset token.
         */
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);

        String tokenValue = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        PasswordResetToken resetToken = new PasswordResetToken();

        resetToken.setToken(tokenValue);
        resetToken.setUser(user);
        resetToken.setExpiresAt(
                LocalDateTime.now().plusMinutes(30)
        );
        resetToken.setUsed(false);

        passwordResetTokenRepository.save(resetToken);

        /*
         * Send reset link through Gmail.
         */
        emailService.sendPasswordResetEmail(
                user.getEmail(),
                tokenValue
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        if (!request.getNewPassword()
                .equals(request.getConfirmPassword())) {

            throw new RuntimeException(
                    "New password and confirm password do not match"
            );
        }

        PasswordResetToken resetToken =
                passwordResetTokenRepository
                        .findByToken(request.getToken())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid or expired reset token"
                                )
                        );

        if (resetToken.isUsed()) {
            throw new RuntimeException(
                    "Invalid or expired reset token"
            );
        }

        if (resetToken.getExpiresAt()
                .isBefore(LocalDateTime.now())) {

            throw new RuntimeException(
                    "Invalid or expired reset token"
            );
        }

        User user = resetToken.getUser();

        user.setPassword(
                passwordEncoder.encode(
                        request.getNewPassword()
                )
        );

        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }
}