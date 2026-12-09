package com.devaihub.backend.controller;

import com.devaihub.backend.dto.github.GitHubConnectionResponse;
import com.devaihub.backend.dto.github.GitHubRepositoryResponse;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.GitHubOAuthService;

import com.devaihub.backend.services.GitHubRepositoryService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.util.List;

@RestController
@RequestMapping("/api/github")
public class GitHubController {

    private final GitHubOAuthService githubOAuthService;
    private final UserRepository userRepository;
    private final GitHubRepositoryService githubRepositoryService;

    public GitHubController(
            GitHubOAuthService githubOAuthService,
            UserRepository userRepository,
            GitHubRepositoryService githubRepositoryService
    ) {
        this.githubOAuthService = githubOAuthService;
        this.userRepository = userRepository;
        this.githubRepositoryService =
                githubRepositoryService;
    }
    /**
     * Starts GitHub OAuth.
     *
     * This endpoint requires the normal DevAI Hub JWT
     * because it is protected by SecurityConfig.
     */


    @GetMapping("/connect-url")
    public ResponseEntity<String> getConnectUrl(
            Authentication authentication
    ) {
        User currentUser = getCurrentUser(authentication);

        String authorizationUrl =
                githubOAuthService.createAuthorizationUrl(currentUser);

        return ResponseEntity.ok(authorizationUrl);
    }


    @GetMapping("/connect")
    public ResponseEntity<Void> connect(
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        String authorizationUrl =
                githubOAuthService
                        .createAuthorizationUrl(currentUser);

        return ResponseEntity
                .status(302)
                .header(
                        HttpHeaders.LOCATION,
                        authorizationUrl
                )
                .build();
    }

    /**
     * GitHub OAuth callback.
     *
     * This endpoint is intentionally public because
     * GitHub redirects the browser here without the
     * DevAI Hub JWT.
     */
    @GetMapping("/oauth/callback")
    public RedirectView callback(
            @RequestParam(required = false)
            String code,

            @RequestParam(required = false)
            String state,

            @RequestParam(required = false)
            String error
    ) {

        if (error != null) {
            return new RedirectView(
                    "http://localhost:5173/?github=error"
            );
        }

        try {

            githubOAuthService.handleCallback(
                    code,
                    state
            );

            return new RedirectView(
                    "http://localhost:5173/?github=connected"
            );

        } catch (Exception exception) {

            return new RedirectView(
                    "http://localhost:5173/?github=error"
            );
        }
    }

    /**
     * Returns the current user's GitHub connection status.
     */
    @GetMapping("/connection")
    public ResponseEntity<GitHubConnectionResponse>
    getConnection(
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                githubOAuthService
                        .getConnection(currentUser)
        );
    }

    /**
     * Removes the local DevAI Hub GitHub connection.
     */
    @DeleteMapping("/connection")
    public ResponseEntity<String> disconnect(
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        githubOAuthService.disconnect(
                currentUser
        );

        return ResponseEntity.ok(
                "GitHub disconnected successfully"
        );
    }

    private User getCurrentUser(
            Authentication authentication
    ) {

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new RuntimeException(
                    "User is not authenticated"
            );
        }

        String email =
                authentication.getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
    @GetMapping("/repositories")
    public ResponseEntity<List<GitHubRepositoryResponse>>
    getRepositories(
            Authentication authentication
    ) {

        User currentUser =
                getCurrentUser(authentication);

        return ResponseEntity.ok(
                githubRepositoryService
                        .getRepositories(currentUser)
        );
    }
}