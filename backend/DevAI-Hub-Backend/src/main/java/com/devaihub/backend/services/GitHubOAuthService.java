package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubConnectionResponse;
import com.devaihub.backend.entity.GitHubConnection;
import com.devaihub.backend.entity.GitHubOAuthState;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.GitHubConnectionRepository;
import com.devaihub.backend.repository.GitHubOAuthStateRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class GitHubOAuthService {

    private static final int STATE_EXPIRATION_MINUTES = 10;

    private final GitHubOAuthStateRepository stateRepository;
    private final GitHubConnectionRepository connectionRepository;
    private final UserRepository userRepository;

    private final RestClient restClient;

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;
    private final String authorizationUri;
    private final String tokenUri;
    private final String apiBaseUrl;
    private final String scope;
    private final String frontendSuccessUrl;
    private final String frontendErrorUrl;

    public GitHubOAuthService(
            GitHubOAuthStateRepository stateRepository,
            GitHubConnectionRepository connectionRepository,
            UserRepository userRepository,

            @Value("${github.oauth.client-id}")
            String clientId,

            @Value("${github.oauth.client-secret}")
            String clientSecret,

            @Value("${github.oauth.redirect-uri}")
            String redirectUri,

            @Value("${github.oauth.authorization-uri}")
            String authorizationUri,

            @Value("${github.oauth.token-uri}")
            String tokenUri,

            @Value("${github.oauth.api-base-url}")
            String apiBaseUrl,

            @Value("${github.oauth.scope}")
            String scope,

            @Value("${github.oauth.frontend-success-url}")
            String frontendSuccessUrl,

            @Value("${github.oauth.frontend-error-url}")
            String frontendErrorUrl
    ) {

        this.stateRepository = stateRepository;
        this.connectionRepository = connectionRepository;
        this.userRepository = userRepository;

        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        this.authorizationUri = authorizationUri;
        this.tokenUri = tokenUri;
        this.apiBaseUrl = apiBaseUrl;
        this.scope = scope;
        this.frontendSuccessUrl = frontendSuccessUrl;
        this.frontendErrorUrl = frontendErrorUrl;

        this.restClient = RestClient.builder().build();
    }

    /**
     * Creates a GitHub OAuth authorization URL
     * for the currently authenticated DevAI Hub user.
     */
    @Transactional
    public String createAuthorizationUrl(User currentUser) {

        String stateValue =
                Base64.getUrlEncoder()
                        .withoutPadding()
                        .encodeToString(
                                UUID.randomUUID()
                                        .toString()
                                        .getBytes()
                        );

        GitHubOAuthState oauthState =
                new GitHubOAuthState();

        oauthState.setState(stateValue);
        oauthState.setUser(currentUser);
        oauthState.setExpiresAt(
                LocalDateTime.now()
                        .plusMinutes(STATE_EXPIRATION_MINUTES)
        );

        stateRepository.save(oauthState);

        return UriComponentsBuilder
                .fromUriString(authorizationUri)
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("scope", scope)
                .queryParam("state", stateValue)
                .build()
                .encode()
                .toUriString();
    }

    /**
     * Handles the GitHub OAuth callback.
     */
    @Transactional
    public void handleCallback(
            String code,
            String state
    ) {

        if (code == null || code.isBlank()) {
            throw new RuntimeException(
                    "GitHub authorization code is missing"
            );
        }

        if (state == null || state.isBlank()) {
            throw new RuntimeException(
                    "GitHub OAuth state is missing"
            );
        }

        GitHubOAuthState oauthState =
                stateRepository
                        .findByState(state)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Invalid GitHub OAuth state"
                                )
                        );

        if (oauthState.getExpiresAt()
                .isBefore(LocalDateTime.now())) {

            stateRepository.delete(oauthState);

            throw new RuntimeException(
                    "GitHub OAuth state has expired"
            );
        }

        User user = oauthState.getUser();

        /*
         * OAuth states are single-use.
         */
        stateRepository.delete(oauthState);

        Map<String, Object> tokenResponse =
                exchangeCodeForToken(code);

        String accessToken =
                getRequiredString(
                        tokenResponse,
                        "access_token"
                );

        String refreshToken =
                getOptionalString(
                        tokenResponse,
                        "refresh_token"
                );

        String grantedScopes =
                getOptionalString(
                        tokenResponse,
                        "scope"
                );

        Integer expiresIn =
                getOptionalInteger(
                        tokenResponse,
                        "expires_in"
                );

        Integer refreshTokenExpiresIn =
                getOptionalInteger(
                        tokenResponse,
                        "refresh_token_expires_in"
                );

        /*
         * Revalidate the GitHub identity using
         * the newly obtained access token.
         */
        Map<String, Object> githubUser =
                getAuthenticatedGitHubUser(
                        accessToken
                );

        Long githubUserId =
                getRequiredLong(
                        githubUser,
                        "id"
                );

        String githubLogin =
                getRequiredString(
                        githubUser,
                        "login"
                );

        String githubName =
                getOptionalString(
                        githubUser,
                        "name"
                );

        String githubAvatarUrl =
                getOptionalString(
                        githubUser,
                        "avatar_url"
                );

        GitHubConnection connection =
                connectionRepository
                        .findByUser(user)
                        .orElseGet(
                                GitHubConnection::new
                        );

        connection.setUser(user);
        connection.setGithubUserId(githubUserId);
        connection.setGithubLogin(githubLogin);
        connection.setGithubName(githubName);
        connection.setGithubAvatarUrl(githubAvatarUrl);

        connection.setAccessToken(accessToken);
        connection.setRefreshToken(refreshToken);

        connection.setScopes(grantedScopes);

        if (expiresIn != null) {
            connection.setAccessTokenExpiresAt(
                    LocalDateTime.now()
                            .plusSeconds(expiresIn)
            );
        } else {
            connection.setAccessTokenExpiresAt(null);
        }

        if (refreshTokenExpiresIn != null) {
            connection.setRefreshTokenExpiresAt(
                    LocalDateTime.now()
                            .plusSeconds(
                                    refreshTokenExpiresIn
                            )
            );
        } else {
            connection.setRefreshTokenExpiresAt(null);
        }

        connectionRepository.save(connection);
    }

    /**
     * Returns the current GitHub connection.
     */
    @Transactional(readOnly = true)
    public GitHubConnectionResponse getConnection(
            User currentUser
    ) {

        return connectionRepository
                .findByUser(currentUser)
                .map(GitHubConnectionResponse::new)
                .orElseGet(() -> {
                    GitHubConnectionResponse response =
                            new GitHubConnectionResponse();

                    return response;
                });
    }

    /**
     * Disconnects GitHub from DevAI Hub.
     *
     * For now this removes the locally stored connection.
     * GitHub authorization revocation will be added in
     * the disconnect/revocation enhancement step.
     */
    @Transactional
    public void disconnect(User currentUser) {

        connectionRepository.deleteByUser(currentUser);
    }

    /**
     * Exchanges the temporary OAuth code for
     * an access token.
     */
    private Map<String, Object> exchangeCodeForToken(
            String code
    ) {

        MultiValueMap<String, String> form =
                new LinkedMultiValueMap<>();

        form.add("client_id", clientId);
        form.add("client_secret", clientSecret);
        form.add("code", code);
        form.add("redirect_uri", redirectUri);

        Map<String, Object> response =
                restClient
                        .post()
                        .uri(tokenUri)
                        .contentType(
                                MediaType.APPLICATION_FORM_URLENCODED
                        )
                        .accept(MediaType.APPLICATION_JSON)
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(form)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "Empty response from GitHub token endpoint"
            );
        }

        if (response.containsKey("error")) {
            throw new RuntimeException(
                    "GitHub OAuth token exchange failed: "
                            + response.get("error")
            );
        }

        return response;
    }

    /**
     * Gets the authenticated GitHub user.
     */
    private Map<String, Object> getAuthenticatedGitHubUser(
            String accessToken
    ) {

        Map<String, Object> response =
                restClient
                        .get()
                        .uri(apiBaseUrl + "/user")
                        .accept(
                                MediaType.parseMediaType(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2022-11-28"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "Empty response from GitHub user API"
            );
        }

        return response;
    }

    private String getRequiredString(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value == null ||
                value.toString().isBlank()) {

            throw new RuntimeException(
                    "GitHub response missing field: " + key
            );
        }

        return value.toString();
    }

    private String getOptionalString(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        return value == null
                ? null
                : value.toString();
    }

    private Integer getOptionalInteger(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.intValue();
        }

        return Integer.valueOf(
                value.toString()
        );
    }

    private Long getRequiredLong(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value == null) {
            throw new RuntimeException(
                    "GitHub response missing field: " + key
            );
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        return Long.valueOf(
                value.toString()
        );
    }
    @Transactional
    public String getAccessToken(User currentUser) {

        GitHubConnection connection =
                connectionRepository.findByUser(currentUser)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub account is not connected"
                                )
                        );

        if (connection.getAccessToken() == null
                || connection.getAccessToken().isBlank()) {

            throw new RuntimeException(
                    "GitHub access token is unavailable"
            );
        }

        LocalDateTime expiresAt =
                connection.getAccessTokenExpiresAt();

        /*
         * Refresh one minute before expiry.
         *
         * This avoids starting a GitHub API request with a token
         * that is about to expire.
         */
        if (expiresAt != null
                && !expiresAt.isAfter(LocalDateTime.now().plusMinutes(1))) {

            return refreshAccessToken(connection);
        }

        return connection.getAccessToken();
    }
    private String refreshAccessToken(
            GitHubConnection connection
    ) {

        if (connection.getRefreshToken() == null
                || connection.getRefreshToken().isBlank()) {

            throw new RuntimeException(
                    "GitHub refresh token is unavailable. " +
                            "Please reconnect your GitHub account."
            );
        }

        MultiValueMap<String, String> formData =
                new LinkedMultiValueMap<>();

        formData.add("client_id", clientId);
        formData.add("client_secret", clientSecret);
        formData.add("grant_type", "refresh_token");
        formData.add(
                "refresh_token",
                connection.getRefreshToken()
        );

        Map<String, Object> response =
                restClient.post()
                        .uri(tokenUri)
                        .contentType(
                                MediaType.APPLICATION_FORM_URLENCODED
                        )
                        .accept(MediaType.APPLICATION_JSON)
                        .body(formData)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub token refresh returned an empty response"
            );
        }

        Object error = response.get("error");

        if (error != null) {
            throw new RuntimeException(
                    "GitHub token refresh failed: " + error
            );
        }

        String newAccessToken =
                response.get("access_token") != null
                        ? response.get("access_token").toString()
                        : null;

        if (newAccessToken == null
                || newAccessToken.isBlank()) {

            throw new RuntimeException(
                    "GitHub token refresh failed: " +
                            "new access token was not returned"
            );
        }

        Object expiresInObject =
                response.get("expires_in");

        if (!(expiresInObject instanceof Number)) {
            throw new RuntimeException(
                    "GitHub token refresh failed: " +
                            "access token expiration was not returned"
            );
        }

        long expiresInSeconds =
                ((Number) expiresInObject).longValue();

        connection.setAccessToken(newAccessToken);

        connection.setAccessTokenExpiresAt(
                LocalDateTime.now()
                        .plusSeconds(expiresInSeconds)
        );

        /*
         * GitHub rotates refresh tokens.
         * Store the newly returned refresh token.
         */
        Object newRefreshTokenObject =
                response.get("refresh_token");

        if (newRefreshTokenObject != null
                && !newRefreshTokenObject.toString().isBlank()) {

            connection.setRefreshToken(
                    newRefreshTokenObject.toString()
            );
        }

        Object refreshTokenExpiresInObject =
                response.get("refresh_token_expires_in");

        if (refreshTokenExpiresInObject instanceof Number) {

            long refreshTokenExpiresInSeconds =
                    ((Number) refreshTokenExpiresInObject)
                            .longValue();

            connection.setRefreshTokenExpiresAt(
                    LocalDateTime.now()
                            .plusSeconds(
                                    refreshTokenExpiresInSeconds
                            )
            );
        }

        Object scopeObject = response.get("scope");

        if (scopeObject != null) {
            connection.setScopes(
                    scopeObject.toString()
            );
        }

        connectionRepository.save(connection);

        return newAccessToken;
    }
}