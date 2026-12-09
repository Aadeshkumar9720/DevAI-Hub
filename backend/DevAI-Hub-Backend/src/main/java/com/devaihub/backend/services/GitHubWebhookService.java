package com.devaihub.backend.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class GitHubWebhookService {

    private final String webhookSecret;

    public GitHubWebhookService(
            @Value("${github.webhook.secret}")
            String webhookSecret
    ) {
        this.webhookSecret = webhookSecret;
    }

    public boolean verifySignature(
            String signature,
            byte[] payload
    ) {

        if (signature == null || signature.isBlank()) {
            return false;
        }

        if (payload == null) {
            return false;
        }

        if (webhookSecret == null
                || webhookSecret.isBlank()) {
            return false;
        }

        try {

            Mac mac =
                    Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey =
                    new SecretKeySpec(
                            webhookSecret.getBytes(
                                    StandardCharsets.UTF_8
                            ),
                            "HmacSHA256"
                    );

            mac.init(secretKey);

            byte[] hash =
                    mac.doFinal(payload);

            StringBuilder hex =
                    new StringBuilder();

            for (byte value : hash) {

                hex.append(
                        String.format(
                                "%02x",
                                value & 0xff
                        )
                );
            }

            String expectedSignature =
                    "sha256=" + hex;

            return MessageDigest.isEqual(
                    expectedSignature.getBytes(
                            StandardCharsets.UTF_8
                    ),
                    signature.getBytes(
                            StandardCharsets.UTF_8
                    )
            );

        } catch (Exception exception) {

            return false;
        }
    }
}