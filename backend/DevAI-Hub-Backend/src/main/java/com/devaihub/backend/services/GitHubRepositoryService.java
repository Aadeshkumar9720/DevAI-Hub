package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubBranchResponse;
import com.devaihub.backend.dto.github.GitHubCommitResponse;
import com.devaihub.backend.dto.github.GitHubFileContentResponse;
import com.devaihub.backend.dto.github.GitHubFileResponse;
import com.devaihub.backend.dto.github.GitHubRepositoryResponse;
import com.devaihub.backend.entity.User;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.devaihub.backend.dto.github.GitHubIssueCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueResponse;
import com.devaihub.backend.dto.github.GitHubIssueUpdateRequest;

import com.devaihub.backend.dto.github.GitHubFileWriteRequest;
import com.devaihub.backend.dto.github.GitHubFileWriteResponse;

import com.devaihub.backend.dto.github.GitHubBranchCreateRequest;
import com.devaihub.backend.dto.github.GitHubBranchCreateResponse;

import com.devaihub.backend.dto.github.GitHubFileDeleteRequest;
import com.devaihub.backend.dto.github.GitHubFileDeleteResponse;

import org.springframework.http.HttpMethod;

import com.devaihub.backend.dto.github.GitHubPullRequestUpdateRequest;

import com.devaihub.backend.dto.github.GitHubPullRequestFileResponse;

import com.devaihub.backend.dto.github.GitHubPullRequestListResponse;

import com.devaihub.backend.dto.github.GitHubPullRequestCreateRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestResponse;

import com.devaihub.backend.dto.github.GitHubPullRequestMergeRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestMergeResponse;

import com.devaihub.backend.dto.github.GitHubPullRequestReviewCommentRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestReviewRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestReviewResponse;

import com.devaihub.backend.dto.github.GitHubIssueCommentCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueCommentResponse;
import com.devaihub.backend.dto.github.GitHubIssueCommentUpdateRequest;

import org.springframework.core.ParameterizedTypeReference;

import com.devaihub.backend.dto.github.GitHubIssueLabelResponse;
import com.devaihub.backend.dto.github.GitHubIssueLabelsRequest;

import com.devaihub.backend.dto.github.GitHubIssueAssigneeResponse;
import com.devaihub.backend.dto.github.GitHubIssueAssigneesRequest;

import com.devaihub.backend.dto.github.GitHubMilestoneCreateRequest;
import com.devaihub.backend.dto.github.GitHubMilestoneResponse;
import com.devaihub.backend.dto.github.GitHubMilestoneUpdateRequest;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class GitHubRepositoryService {

    private final GitHubOAuthService githubOAuthService;

    private final RestClient restClient;

    private static final String GITHUB_API =
            "https://api.github.com";

    public GitHubRepositoryService(
            GitHubOAuthService githubOAuthService
    ) {
        this.githubOAuthService =
                githubOAuthService;

        this.restClient =
                RestClient.builder().build();
    }

    // ============================================================
    // GET USER REPOSITORIES
    // ============================================================

    public List<GitHubRepositoryResponse> getRepositories(
            User currentUser
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        List<GitHubRepositoryResponse> repositories =
                new ArrayList<>();

        int page = 1;

        while (true) {

            int currentPage = page;

            List<Map<String, Object>> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path("/user/repos")
                                    .queryParam("visibility", "all")
                                    .queryParam(
                                            "affiliation",
                                            "owner,collaborator,organization_member"
                                    )
                                    .queryParam("sort", "updated")
                                    .queryParam("direction", "desc")
                                    .queryParam("per_page", 100)
                                    .queryParam("page", currentPage)
                                    .build())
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
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (response == null || response.isEmpty()) {
                break;
            }

            for (Map<String, Object> repository : response) {
                repositories.add(
                        mapRepository(repository)
                );
            }

            if (response.size() < 100) {
                break;
            }

            page++;
        }

        return repositories;
    }

    // ============================================================
    // MAP REPOSITORY
    // ============================================================

    private GitHubRepositoryResponse mapRepository(
            Map<String, Object> repository
    ) {

        GitHubRepositoryResponse response =
                new GitHubRepositoryResponse();

        response.setId(
                getLong(repository, "id")
        );

        response.setName(
                getString(repository, "name")
        );

        response.setFullName(
                getString(repository, "full_name")
        );

        response.setDescription(
                getString(repository, "description")
        );

        response.setHtmlUrl(
                getString(repository, "html_url")
        );

        response.setCloneUrl(
                getString(repository, "clone_url")
        );

        response.setDefaultBranch(
                getString(repository, "default_branch")
        );

        response.setPrivate(
                getBoolean(repository, "private")
        );

        response.setFork(
                getBoolean(repository, "fork")
        );

        response.setLanguage(
                getString(repository, "language")
        );

        response.setStargazersCount(
                getInteger(
                        repository,
                        "stargazers_count"
                )
        );

        response.setForksCount(
                getInteger(
                        repository,
                        "forks_count"
                )
        );

        response.setOpenIssuesCount(
                getInteger(
                        repository,
                        "open_issues_count"
                )
        );

        Object ownerObject =
                repository.get("owner");

        if (ownerObject instanceof Map<?, ?> owner) {

            Object login =
                    owner.get("login");

            Object avatarUrl =
                    owner.get("avatar_url");

            if (login != null) {
                response.setOwnerLogin(
                        login.toString()
                );
            }

            if (avatarUrl != null) {
                response.setOwnerAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        return response;
    }

    // ============================================================
    // HELPER METHODS
    // ============================================================

    private String getString(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        return value == null
                ? null
                : value.toString();
    }

    private Long getLong(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value instanceof Number number) {
            return number.longValue();
        }

        if (value != null) {
            return Long.valueOf(
                    value.toString()
            );
        }

        return null;
    }

    private Integer getInteger(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value instanceof Number number) {
            return number.intValue();
        }

        if (value != null) {
            return Integer.valueOf(
                    value.toString()
            );
        }

        return null;
    }

    private boolean getBoolean(
            Map<String, Object> data,
            String key
    ) {

        Object value = data.get(key);

        if (value instanceof Boolean bool) {
            return bool;
        }

        return value != null &&
                Boolean.parseBoolean(
                        value.toString()
                );
    }

    // ============================================================
    // GET SINGLE REPOSITORY
    // ============================================================

    public GitHubRepositoryResponse getRepositoryById(
            User currentUser,
            Long repositoryId,
            String fullName
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        Map<String, Object> repository =
                restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .scheme("https")
                                .host("api.github.com")
                                .path(
                                        "/repos/{owner}/{repo}"
                                )
                                .build(
                                        owner,
                                        repositoryName
                                ))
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (repository == null) {
            throw new RuntimeException(
                    "GitHub repository was not found"
            );
        }

        return mapRepository(repository);
    }

    // ============================================================
    // GET BRANCHES
    // ============================================================

    public List<GitHubBranchResponse> getBranches(
            User currentUser,
            String fullName
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        List<GitHubBranchResponse> branches =
                new ArrayList<>();

        int page = 1;

        while (true) {

            int currentPage = page;

            List<Map<String, Object>> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/branches"
                                    )
                                    .queryParam(
                                            "per_page",
                                            100
                                    )
                                    .queryParam(
                                            "page",
                                            currentPage
                                    )
                                    .build(
                                            owner,
                                            repositoryName
                                    ))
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
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (response == null || response.isEmpty()) {
                break;
            }

            for (Map<String, Object> branch : response) {
                branches.add(
                        mapBranch(branch)
                );
            }

            if (response.size() < 100) {
                break;
            }

            page++;
        }

        return branches;
    }

    // ============================================================
    // MAP BRANCH
    // ============================================================

    private GitHubBranchResponse mapBranch(
            Map<String, Object> branch
    ) {

        GitHubBranchResponse response =
                new GitHubBranchResponse();

        response.setName(
                getString(branch, "name")
        );

        response.setProtectedBranch(
                getBoolean(branch, "protected")
        );

        Object commitObject =
                branch.get("commit");

        if (commitObject instanceof Map<?, ?> commit) {

            Object sha =
                    commit.get("sha");

            if (sha != null) {
                response.setSha(
                        sha.toString()
                );
            }

            Object url =
                    commit.get("url");

            if (url != null) {
                response.setCommitUrl(
                        url.toString()
                );
            }
        }

        return response;
    }

    // ============================================================
    // GET COMMITS
    // ============================================================

    public List<GitHubCommitResponse> getCommits(
            User currentUser,
            String fullName
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        List<GitHubCommitResponse> commits =
                new ArrayList<>();

        int page = 1;

        while (true) {

            int currentPage = page;

            List<Map<String, Object>> response =
                    restClient.get()
                            .uri(uriBuilder -> uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/commits"
                                    )
                                    .queryParam(
                                            "per_page",
                                            100
                                    )
                                    .queryParam(
                                            "page",
                                            currentPage
                                    )
                                    .build(
                                            owner,
                                            repositoryName
                                    ))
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
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (response == null || response.isEmpty()) {
                break;
            }

            for (Map<String, Object> commit : response) {
                commits.add(
                        mapCommit(commit)
                );
            }

            if (response.size() < 100) {
                break;
            }

            page++;
        }

        return commits;
    }

    // ============================================================
    // MAP COMMIT
    // ============================================================

    private GitHubCommitResponse mapCommit(
            Map<String, Object> commit
    ) {

        GitHubCommitResponse response =
                new GitHubCommitResponse();

        response.setSha(
                getString(commit, "sha")
        );

        response.setHtmlUrl(
                getString(commit, "html_url")
        );

        Object commitObject =
                commit.get("commit");

        if (commitObject instanceof Map<?, ?> commitDetails) {

            Object message =
                    commitDetails.get("message");

            if (message != null) {
                response.setMessage(
                        message.toString()
                );
            }

            Object authorObject =
                    commitDetails.get("author");

            if (authorObject instanceof Map<?, ?> author) {

                Object name =
                        author.get("name");

                Object email =
                        author.get("email");

                Object date =
                        author.get("date");

                if (name != null) {
                    response.setAuthorName(
                            name.toString()
                    );
                }

                if (email != null) {
                    response.setAuthorEmail(
                            email.toString()
                    );
                }

                if (date != null) {
                    response.setAuthorDate(
                            parseGitHubDate(
                                    date.toString()
                            )
                    );
                }
            }

            Object committerObject =
                    commitDetails.get("committer");

            if (committerObject instanceof Map<?, ?> committer) {

                Object name =
                        committer.get("name");

                Object email =
                        committer.get("email");

                Object date =
                        committer.get("date");

                if (name != null) {
                    response.setCommitterName(
                            name.toString()
                    );
                }

                if (email != null) {
                    response.setCommitterEmail(
                            email.toString()
                    );
                }

                if (date != null) {
                    response.setCommitterDate(
                            parseGitHubDate(
                                    date.toString()
                            )
                    );
                }
            }

            Object verificationObject =
                    commitDetails.get("verification");

            if (verificationObject instanceof Map<?, ?> verification) {

                Object verified =
                        verification.get("verified");

                Object reason =
                        verification.get("reason");

                if (verified instanceof Boolean value) {
                    response.setVerified(value);
                }

                if (reason != null) {
                    response.setVerificationReason(
                            reason.toString()
                    );
                }
            }
        }

        Object authorObject =
                commit.get("author");

        if (authorObject instanceof Map<?, ?> author) {

            Object login =
                    author.get("login");

            Object avatarUrl =
                    author.get("avatar_url");

            if (login != null) {
                response.setAuthorLogin(
                        login.toString()
                );
            }

            if (avatarUrl != null) {
                response.setAuthorAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        Object committerObject =
                commit.get("committer");

        if (committerObject instanceof Map<?, ?> committer) {

            Object login =
                    committer.get("login");

            Object avatarUrl =
                    committer.get("avatar_url");

            if (login != null) {
                response.setCommitterLogin(
                        login.toString()
                );
            }

            if (avatarUrl != null) {
                response.setCommitterAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        return response;
    }

    // ============================================================
    // PARSE GITHUB DATE
    // ============================================================

    private LocalDateTime parseGitHubDate(
            String date
    ) {

        try {

            return java.time.OffsetDateTime
                    .parse(date)
                    .toLocalDateTime();

        } catch (Exception exception) {

            return null;
        }
    }

    // ============================================================
    // GET REPOSITORY FILES / DIRECTORY TREE
    // ============================================================

    public List<GitHubFileResponse> getFiles(
            User currentUser,
            String fullName,
            String path
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        String requestedPath =
                path == null
                        ? ""
                        : path.trim();

        Object response =
                restClient.get()
                        .uri(uriBuilder -> {

                            uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/contents"
                                    );

                            if (!requestedPath.isBlank()) {

                                uriBuilder
                                        .pathSegment(
                                                requestedPath.split("/")
                                        );
                            }

                            return uriBuilder.build(
                                    owner,
                                    repositoryName
                            );
                        })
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Object.class);

        List<GitHubFileResponse> files =
                new ArrayList<>();

        if (response instanceof List<?> responseList) {

            for (Object item : responseList) {

                if (item instanceof Map<?, ?> file) {

                    files.add(
                            mapFile(file)
                    );
                }
            }

        } else if (response instanceof Map<?, ?> file) {

            /*
             * A file path returns one object rather than
             * a directory array.
             */

            files.add(
                    mapFile(file)
            );
        }

        return files;
    }

    // ============================================================
    // MAP FILE
    // ============================================================

    private GitHubFileResponse mapFile(
            Map<?, ?> file
    ) {

        GitHubFileResponse response =
                new GitHubFileResponse();

        Object name =
                file.get("name");

        Object path =
                file.get("path");

        Object sha =
                file.get("sha");

        Object type =
                file.get("type");

        Object size =
                file.get("size");

        Object htmlUrl =
                file.get("html_url");

        Object downloadUrl =
                file.get("download_url");

        Object gitUrl =
                file.get("git_url");

        if (name != null) {
            response.setName(
                    name.toString()
            );
        }

        if (path != null) {
            response.setPath(
                    path.toString()
            );
        }

        if (sha != null) {
            response.setSha(
                    sha.toString()
            );
        }

        if (type != null) {
            response.setType(
                    type.toString()
            );
        }

        if (size instanceof Number number) {
            response.setSize(
                    number.longValue()
            );
        }

        if (htmlUrl != null) {
            response.setHtmlUrl(
                    htmlUrl.toString()
            );
        }

        if (downloadUrl != null) {
            response.setDownloadUrl(
                    downloadUrl.toString()
            );
        }

        if (gitUrl != null) {
            response.setGitUrl(
                    gitUrl.toString()
            );
        }

        return response;
    }

    // ============================================================
    // GET FILE CONTENT
    // ============================================================

    public GitHubFileContentResponse getFileContent(
            User currentUser,
            String fullName,
            String path
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {

            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        if (path == null || path.isBlank()) {

            throw new RuntimeException(
                    "GitHub file path is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        String requestedPath =
                path.trim();

        Map<?, ?> response =
                restClient.get()
                        .uri(uriBuilder -> {

                            uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/contents"
                                    )
                                    .pathSegment(
                                            requestedPath.split("/")
                                    );

                            return uriBuilder.build(
                                    owner,
                                    repositoryName
                            );
                        })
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (response == null) {

            throw new RuntimeException(
                    "GitHub returned an empty response"
            );
        }

        Object type =
                response.get("type");

        if (type == null
                || !"file".equals(type.toString())) {

            throw new RuntimeException(
                    "The specified path is not a file"
            );
        }

        GitHubFileContentResponse file =
                new GitHubFileContentResponse();

        Object name =
                response.get("name");

        Object filePath =
                response.get("path");

        Object sha =
                response.get("sha");

        Object size =
                response.get("size");

        Object htmlUrl =
                response.get("html_url");

        Object downloadUrl =
                response.get("download_url");

        Object gitUrl =
                response.get("git_url");

        Object content =
                response.get("content");

        Object encoding =
                response.get("encoding");

        if (name != null) {

            file.setName(
                    name.toString()
            );
        }

        if (filePath != null) {

            file.setPath(
                    filePath.toString()
            );
        }

        if (sha != null) {

            file.setSha(
                    sha.toString()
            );
        }

        file.setType("file");

        if (size instanceof Number number) {

            file.setSize(
                    number.longValue()
            );
        }

        if (htmlUrl != null) {

            file.setHtmlUrl(
                    htmlUrl.toString()
            );
        }

        if (downloadUrl != null) {

            file.setDownloadUrl(
                    downloadUrl.toString()
            );
        }

        if (gitUrl != null) {

            file.setGitUrl(
                    gitUrl.toString()
            );
        }

        if (encoding != null) {

            file.setEncoding(
                    encoding.toString()
            );
        }

        // ========================================================
        // DECODE BASE64 FILE CONTENT
        // ========================================================

        if (content != null) {

            String encodedContent =
                    content.toString()
                            .replaceAll("\\s+", "");

            try {

                byte[] decodedBytes =
                        Base64.getDecoder()
                                .decode(encodedContent);

                file.setContent(
                        new String(
                                decodedBytes,
                                StandardCharsets.UTF_8
                        )
                );

            } catch (IllegalArgumentException exception) {

                throw new RuntimeException(
                        "Unable to decode GitHub file content",
                        exception
                );
            }
        }

        return file;
    }
    // ============================================================
// CREATE / UPDATE GITHUB FILE
// ============================================================

    public GitHubFileWriteResponse writeFile(
            User currentUser,
            String fullName,
            GitHubFileWriteRequest request
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        if (request == null) {
            throw new RuntimeException(
                    "GitHub file request is required"
            );
        }

        if (request.getPath() == null
                || request.getPath().isBlank()) {

            throw new RuntimeException(
                    "GitHub file path is required"
            );
        }

        if (request.getContent() == null) {
            throw new RuntimeException(
                    "GitHub file content is required"
            );
        }

        if (request.getCommitMessage() == null
                || request.getCommitMessage().isBlank()) {

            throw new RuntimeException(
                    "GitHub commit message is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];
        String repositoryName = parts[1];

        String requestedPath =
                request.getPath().trim();

        String branch =
                request.getBranch() == null
                        || request.getBranch().isBlank()
                        ? null
                        : request.getBranch().trim();

        /*
         * Check whether the file already exists.
         *
         * Existing file -> GitHub requires SHA.
         * New file -> SHA is omitted.
         */

        String existingSha = null;

        try {

            Map<?, ?> existingFile =
                    restClient.get()
                            .uri(uriBuilder -> {

                                uriBuilder
                                        .scheme("https")
                                        .host("api.github.com")
                                        .path(
                                                "/repos/{owner}/{repo}/contents"
                                        )
                                        .pathSegment(
                                                requestedPath.split("/")
                                        );

                                if (branch != null) {

                                    uriBuilder.queryParam(
                                            "ref",
                                            branch
                                    );
                                }

                                return uriBuilder.build(
                                        owner,
                                        repositoryName
                                );
                            })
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
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(Map.class);

            if (existingFile != null) {

                Object type =
                        existingFile.get("type");

                if (type != null
                        && "file".equals(
                        type.toString()
                )) {

                    Object sha =
                            existingFile.get("sha");

                    if (sha != null) {
                        existingSha =
                                sha.toString();
                    }
                }
            }

        } catch (Exception exception) {

            /*
             * A 404 here means the file does not exist,
             * so we continue as a create operation.
             *
             * Other GitHub errors will be handled by the
             * write request itself.
             */
        }

        String encodedContent =
                Base64.getEncoder()
                        .encodeToString(
                                request.getContent()
                                        .getBytes(
                                                StandardCharsets.UTF_8
                                        )
                        );

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put(
                "message",
                request.getCommitMessage()
        );

        requestBody.put(
                "content",
                encodedContent
        );

        if (existingSha != null) {

            requestBody.put(
                    "sha",
                    existingSha
            );
        }

        if (branch != null) {

            requestBody.put(
                    "branch",
                    branch
            );
        }

        Map<?, ?> response =
                restClient.put()
                        .uri(uriBuilder -> {

                            uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/contents"
                                    )
                                    .pathSegment(
                                            requestedPath.split("/")
                                    );

                            return uriBuilder.build(
                                    owner,
                                    repositoryName
                            );
                        })
                        .contentType(
                                MediaType.parseMediaType(
                                        "application/json"
                                )
                        )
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {

            throw new RuntimeException(
                    "GitHub returned an empty response"
            );
        }

        GitHubFileWriteResponse result =
                new GitHubFileWriteResponse();

        Object contentObject =
                response.get("content");

        if (contentObject instanceof Map<?, ?> content) {

            Object name =
                    content.get("name");

            Object path =
                    content.get("path");

            Object sha =
                    content.get("sha");

            if (name != null) {

                result.setFileName(
                        name.toString()
                );
            }

            if (path != null) {

                result.setFilePath(
                        path.toString()
                );
            }

            if (sha != null) {

                result.setFileSha(
                        sha.toString()
                );
            }
        }

        Object commitObject =
                response.get("commit");

        if (commitObject instanceof Map<?, ?> commit) {

            Object sha =
                    commit.get("sha");

            Object htmlUrl =
                    commit.get("html_url");

            if (sha != null) {

                result.setCommitSha(
                        sha.toString()
                );
            }

            if (htmlUrl != null) {

                result.setCommitUrl(
                        htmlUrl.toString()
                );
            }
        }

        result.setBranch(branch);

        return result;
    }
    // ============================================================
// CREATE GITHUB BRANCH
// ============================================================

    public GitHubBranchCreateResponse createBranch(
            User currentUser,
            String fullName,
            GitHubBranchCreateRequest request
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        if (request == null) {
            throw new RuntimeException(
                    "GitHub branch request is required"
            );
        }

        if (request.getBranchName() == null
                || request.getBranchName().isBlank()) {

            throw new RuntimeException(
                    "GitHub branch name is required"
            );
        }

        if (request.getSourceBranch() == null
                || request.getSourceBranch().isBlank()) {

            throw new RuntimeException(
                    "GitHub source branch is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];
        String repositoryName = parts[1];

        String branchName =
                request.getBranchName().trim();

        String sourceBranch =
                request.getSourceBranch().trim();

        /*
         * Basic branch-name validation.
         *
         * The actual GitHub API remains the final authority
         * on whether a branch name is valid.
         */

        if (branchName.startsWith("refs/")
                || branchName.contains("..")
                || branchName.contains(" ")
                || branchName.contains("~")
                || branchName.contains("^")
                || branchName.contains(":")
                || branchName.contains("?")
                || branchName.contains("*")
                || branchName.contains("[")
                || branchName.contains("\\")) {

            throw new RuntimeException(
                    "Invalid GitHub branch name"
            );
        }

        // ========================================================
        // GET SOURCE BRANCH
        // ========================================================

        Map<?, ?> sourceReference =
                restClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .scheme("https")
                                .host("api.github.com")
                                .path(
                                        "/repos/{owner}/{repo}/git/ref/heads/{branch}"
                                )
                                .build(
                                        owner,
                                        repositoryName,
                                        sourceBranch
                                ))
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (sourceReference == null) {
            throw new RuntimeException(
                    "GitHub source branch was not found"
            );
        }

        Object sourceObject =
                sourceReference.get("object");

        if (!(sourceObject instanceof Map<?, ?> sourceCommit)) {

            throw new RuntimeException(
                    "Unable to determine source branch commit"
            );
        }

        Object sourceSha =
                sourceCommit.get("sha");

        if (sourceSha == null
                || sourceSha.toString().isBlank()) {

            throw new RuntimeException(
                    "Unable to determine source branch SHA"
            );
        }

        String sourceCommitSha =
                sourceSha.toString();

        // ========================================================
        // CREATE NEW GIT REFERENCE
        // ========================================================

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put(
                "ref",
                "refs/heads/" + branchName
        );

        requestBody.put(
                "sha",
                sourceCommitSha
        );

        Map<?, ?> response =
                restClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .scheme("https")
                                .host("api.github.com")
                                .path(
                                        "/repos/{owner}/{repo}/git/refs"
                                )
                                .build(
                                        owner,
                                        repositoryName
                                ))
                        .contentType(
                                MediaType.parseMediaType(
                                        "application/json"
                                )
                        )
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub returned an empty branch response"
            );
        }

        GitHubBranchCreateResponse result =
                new GitHubBranchCreateResponse();

        result.setBranchName(branchName);

        Object ref =
                response.get("ref");

        if (ref != null) {
            result.setRef(
                    ref.toString()
            );
        }

        Object url =
                response.get("url");

        if (url != null) {
            result.setUrl(
                    url.toString()
            );
        }

        Object object =
                response.get("object");

        if (object instanceof Map<?, ?> createdObject) {

            Object sha =
                    createdObject.get("sha");

            if (sha != null) {
                result.setSha(
                        sha.toString()
                );
            }
        }

        return result;
    }
    // ============================================================
// DELETE GITHUB FILE
// ============================================================

    public GitHubFileDeleteResponse deleteFile(
            User currentUser,
            String fullName,
            GitHubFileDeleteRequest request
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        if (request == null) {
            throw new RuntimeException(
                    "GitHub file delete request is required"
            );
        }

        if (request.getPath() == null
                || request.getPath().isBlank()) {

            throw new RuntimeException(
                    "GitHub file path is required"
            );
        }

        if (request.getCommitMessage() == null
                || request.getCommitMessage().isBlank()) {

            throw new RuntimeException(
                    "GitHub commit message is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        String requestedPath =
                request.getPath().trim();

        String branch =
                request.getBranch() == null
                        || request.getBranch().isBlank()
                        ? null
                        : request.getBranch().trim();

        // ========================================================
        // GET CURRENT FILE
        // ========================================================

        Map<?, ?> existingFile =
                restClient.get()
                        .uri(uriBuilder -> {

                            uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/contents"
                                    )
                                    .pathSegment(
                                            requestedPath.split("/")
                                    );

                            if (branch != null) {

                                uriBuilder.queryParam(
                                        "ref",
                                        branch
                                );
                            }

                            return uriBuilder.build(
                                    owner,
                                    repositoryName
                            );
                        })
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (existingFile == null) {

            throw new RuntimeException(
                    "GitHub file was not found"
            );
        }

        Object type =
                existingFile.get("type");

        if (type == null
                || !"file".equals(type.toString())) {

            throw new RuntimeException(
                    "The specified path is not a file"
            );
        }

        Object shaObject =
                existingFile.get("sha");

        if (shaObject == null
                || shaObject.toString().isBlank()) {

            throw new RuntimeException(
                    "Unable to determine current GitHub file SHA"
            );
        }

        String fileSha =
                shaObject.toString();

        Object nameObject =
                existingFile.get("name");

        Object pathObject =
                existingFile.get("path");

        // ========================================================
        // DELETE FILE
        // ========================================================

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put(
                "message",
                request.getCommitMessage()
        );

        requestBody.put(
                "sha",
                fileSha
        );

        if (branch != null) {

            requestBody.put(
                    "branch",
                    branch
            );
        }

        Map<?, ?> response =
                restClient.method(HttpMethod.DELETE)
                        .uri(uriBuilder -> {

                            uriBuilder
                                    .scheme("https")
                                    .host("api.github.com")
                                    .path(
                                            "/repos/{owner}/{repo}/contents"
                                    )
                                    .pathSegment(
                                            requestedPath.split("/")
                                    );

                            return uriBuilder.build(
                                    owner,
                                    repositoryName
                            );
                        })
                        .contentType(
                                MediaType.parseMediaType(
                                        "application/json"
                                )
                        )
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        GitHubFileDeleteResponse result =
                new GitHubFileDeleteResponse();

        if (nameObject != null) {

            result.setFileName(
                    nameObject.toString()
            );
        }

        if (pathObject != null) {

            result.setFilePath(
                    pathObject.toString()
            );
        }

        if (branch != null) {

            result.setBranch(branch);
        }

        // ========================================================
        // COMMIT INFORMATION
        // ========================================================

        if (response != null) {

            Object commitObject =
                    response.get("commit");

            if (commitObject instanceof Map<?, ?> commit) {

                Object commitSha =
                        commit.get("sha");

                Object commitUrl =
                        commit.get("html_url");

                if (commitSha != null) {

                    result.setCommitSha(
                            commitSha.toString()
                    );
                }

                if (commitUrl != null) {

                    result.setCommitUrl(
                            commitUrl.toString()
                    );
                }
            }
        }

        return result;
    }
    // ============================================================
// CREATE GITHUB PULL REQUEST
// ============================================================

    // ============================================================
// CREATE GITHUB PULL REQUEST
// ============================================================

    public GitHubPullRequestResponse createPullRequest(
            User currentUser,
            String fullName,
            GitHubPullRequestCreateRequest request
    ) {

        String accessToken =
                githubOAuthService
                        .getAccessToken(currentUser);

        if (fullName == null || fullName.isBlank()) {
            throw new RuntimeException(
                    "GitHub repository full name is required"
            );
        }

        if (request == null) {
            throw new RuntimeException(
                    "GitHub pull request request is required"
            );
        }

        if (request.getTitle() == null
                || request.getTitle().isBlank()) {

            throw new RuntimeException(
                    "Pull request title is required"
            );
        }

        if (request.getHeadBranch() == null
                || request.getHeadBranch().isBlank()) {

            throw new RuntimeException(
                    "Pull request head branch is required"
            );
        }

        if (request.getBaseBranch() == null
                || request.getBaseBranch().isBlank()) {

            throw new RuntimeException(
                    "Pull request base branch is required"
            );
        }

        String[] parts =
                fullName.split("/", 2);

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {

            throw new RuntimeException(
                    "Invalid GitHub repository full name"
            );
        }

        String owner = parts[0];

        String repositoryName = parts[1];

        String rawHeadBranch =
                request.getHeadBranch().trim();

        String baseBranch =
                request.getBaseBranch().trim();

        if (rawHeadBranch.equals(baseBranch)) {

            throw new RuntimeException(
                    "Head branch and base branch must be different"
            );
        }

        /*
         * For a pull request inside the same repository,
         * GitHub expects the plain branch name.
         *
         * Example:
         * head = devaihub-pr-frontend-test
         * base = main
         */
        String headBranch = rawHeadBranch;


        // ========================================================
        // VERIFY HEAD BRANCH AGAINST GITHUB BRANCH LIST
        // ========================================================

        List<GitHubBranchResponse> availableBranches =
                getBranches(
                        currentUser,
                        fullName
                );

        boolean headBranchFound =
                availableBranches.stream()
                        .anyMatch(
                                branch ->
                                        rawHeadBranch.equals(
                                                branch.getName()
                                        )
                        );

        if (!headBranchFound) {

            String availableBranchNames =
                    availableBranches.stream()
                            .map(
                                    GitHubBranchResponse::getName
                            )
                            .filter(
                                    Objects::nonNull
                            )
                            .reduce(
                                    (first, second) ->
                                            first + ", " + second
                            )
                            .orElse("none");

            throw new RuntimeException(
                    "HEAD BRANCH NOT FOUND BY GITHUB API. " +
                            "Requested: '" +
                            rawHeadBranch +
                            "'. " +
                            "Branches visible to DevAI Hub: [" +
                            availableBranchNames +
                            "]"
            );
        }


        // ========================================================
        // VERIFY BASE BRANCH AGAINST GITHUB BRANCH LIST
        // ========================================================

        boolean baseBranchFound =
                availableBranches.stream()
                        .anyMatch(
                                branch ->
                                        baseBranch.equals(
                                                branch.getName()
                                        )
                        );

        if (!baseBranchFound) {

            String availableBranchNames =
                    availableBranches.stream()
                            .map(
                                    GitHubBranchResponse::getName
                            )
                            .filter(
                                    Objects::nonNull
                            )
                            .reduce(
                                    (first, second) ->
                                            first + ", " + second
                            )
                            .orElse("none");

            throw new RuntimeException(
                    "BASE BRANCH NOT FOUND BY GITHUB API. " +
                            "Requested: '" +
                            baseBranch +
                            "'. " +
                            "Branches visible to DevAI Hub: [" +
                            availableBranchNames +
                            "]"
            );
        }


        // ========================================================
        // CREATE PULL REQUEST BODY
        // ========================================================

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put(
                "title",
                request.getTitle().trim()
        );

        requestBody.put(
                "head",
                headBranch
        );

        requestBody.put(
                "base",
                baseBranch
        );

        if (request.getDescription() != null) {

            requestBody.put(
                    "body",
                    request.getDescription()
            );
        }

        requestBody.put(
                "draft",
                request.isDraft()
        );

        requestBody.put(
                "maintainer_can_modify",
                request.isMaintainerCanModify()
        );


        // ========================================================
        // CREATE PULL REQUEST
        // ========================================================

        Map<?, ?> response =
                restClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .scheme("https")
                                .host("api.github.com")
                                .path(
                                        "/repos/{owner}/{repo}/pulls"
                                )
                                .build(
                                        owner,
                                        repositoryName
                                ))
                        .contentType(
                                MediaType.parseMediaType(
                                        "application/json"
                                )
                        )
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
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {

            throw new RuntimeException(
                    "GitHub returned an empty pull request response"
            );
        }

        return mapPullRequest(response);
    }
    // ============================================================
// MAP PULL REQUEST
// ============================================================

    private GitHubPullRequestResponse mapPullRequest(
            Map<?, ?> pullRequest
    ) {

        GitHubPullRequestResponse response =
                new GitHubPullRequestResponse();

        Object number =
                pullRequest.get("number");

        if (number instanceof Number value) {

            response.setNumber(
                    value.longValue()
            );
        }

        Object title =
                pullRequest.get("title");

        if (title != null) {

            response.setTitle(
                    title.toString()
            );
        }

        Object body =
                pullRequest.get("body");

        if (body != null) {

            response.setDescription(
                    body.toString()
            );
        }

        Object state =
                pullRequest.get("state");

        if (state != null) {

            response.setState(
                    state.toString()
            );
        }

        Object draft =
                pullRequest.get("draft");

        if (draft instanceof Boolean value) {

            response.setDraft(value);
        }

        Object htmlUrl =
                pullRequest.get("html_url");

        if (htmlUrl != null) {

            response.setHtmlUrl(
                    htmlUrl.toString()
            );
        }

        Object apiUrl =
                pullRequest.get("url");

        if (apiUrl != null) {

            response.setApiUrl(
                    apiUrl.toString()
            );
        }

        Object createdAt =
                pullRequest.get("created_at");

        if (createdAt != null) {

            response.setCreatedAt(
                    createdAt.toString()
            );
        }

        Object updatedAt =
                pullRequest.get("updated_at");

        if (updatedAt != null) {

            response.setUpdatedAt(
                    updatedAt.toString()
            );
        }

        Object mergedAt =
                pullRequest.get("merged_at");

        if (mergedAt != null) {

            response.setMergedAt(
                    mergedAt.toString()
            );
        }

        // ========================================================
        // HEAD
        // ========================================================

        Object headObject =
                pullRequest.get("head");

        if (headObject instanceof Map<?, ?> head) {

            Object ref =
                    head.get("ref");

            Object sha =
                    head.get("sha");

            if (ref != null) {

                response.setHeadBranch(
                        ref.toString()
                );
            }

            if (sha != null) {

                response.setHeadSha(
                        sha.toString()
                );
            }
        }

        // ========================================================
        // BASE
        // ========================================================

        Object baseObject =
                pullRequest.get("base");

        if (baseObject instanceof Map<?, ?> base) {

            Object ref =
                    base.get("ref");

            Object sha =
                    base.get("sha");

            if (ref != null) {

                response.setBaseBranch(
                        ref.toString()
                );
            }

            if (sha != null) {

                response.setBaseSha(
                        sha.toString()
                );
            }
        }

        // ========================================================
        // AUTHOR
        // ========================================================

        Object userObject =
                pullRequest.get("user");

        if (userObject instanceof Map<?, ?> user) {

            Object login =
                    user.get("login");

            Object avatarUrl =
                    user.get("avatar_url");

            if (login != null) {

                response.setAuthorLogin(
                        login.toString()
                );
            }

            if (avatarUrl != null) {

                response.setAuthorAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        return response;
    }
    public GitHubPullRequestListResponse getPullRequests(
            User currentUser,
            String fullName,
            String state
    ) {
        String accessToken = githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        String[] repositoryParts = fullName.trim().split("/", 2);
        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        String requestedState =
                state == null || state.isBlank()
                        ? "open"
                        : state.trim().toLowerCase();

        if (!requestedState.equals("open")
                && !requestedState.equals("closed")
                && !requestedState.equals("all")) {
            throw new IllegalArgumentException(
                    "Pull request state must be open, closed, or all"
            );
        }

        List<GitHubPullRequestResponse> pullRequests = new ArrayList<>();

        int currentPage = 1;
        int perPage = 100;

        while (true) {
            final int page = currentPage;

            List<Map<String, Object>> pageResponse =
                    restClient.get()
                            .uri(GITHUB_API
                                            + "/repos/{owner}/{repo}/pulls"
                                            + "?state={state}"
                                            + "&sort=created"
                                            + "&direction=desc"
                                            + "&per_page={perPage}"
                                            + "&page={page}",
                                    owner,
                                    repo,
                                    requestedState,
                                    perPage,
                                    page)
                            .accept(MediaType.valueOf("application/vnd.github+json"))
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (pageResponse == null || pageResponse.isEmpty()) {
                break;
            }

            for (Map<String, Object> pullRequest : pageResponse) {
                pullRequests.add(mapPullRequest(pullRequest));
            }

            if (pageResponse.size() < perPage) {
                break;
            }

            currentPage++;
        }

        return new GitHubPullRequestListResponse(
                pullRequests,
                1,
                pullRequests.size()
        );
    }
    public GitHubPullRequestResponse getPullRequest(
            User currentUser,
            String fullName,
            Long pullNumber
    ) {
        String accessToken = githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        String[] repositoryParts = fullName.trim().split("/", 2);
        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<?, ?> pullRequest =
                restClient.get()
                        .uri(
                                GITHUB_API + "/repos/{owner}/{repo}/pulls/{pullNumber}",
                                owner,
                                repo,
                                pullNumber
                        )
                        .accept(MediaType.valueOf("application/vnd.github+json"))
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (pullRequest == null) {
            throw new RuntimeException(
                    "GitHub pull request response was empty"
            );
        }

        return mapPullRequest(pullRequest);
    }
    private void validateRepositoryFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "GitHub repository full name is required"
            );
        }

        String trimmed = fullName.trim();

        if (!trimmed.contains("/")
                || trimmed.indexOf("/") != trimmed.lastIndexOf("/")
                || trimmed.startsWith("/")
                || trimmed.endsWith("/")) {
            throw new IllegalArgumentException(
                    "GitHub repository full name must be in owner/repository format"
            );
        }
    }
    public GitHubPullRequestMergeResponse mergePullRequest(
            User currentUser,
            String fullName,
            Long pullNumber,
            GitHubPullRequestMergeRequest request
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Merge request is required"
            );
        }

        String mergeMethod = request.getMergeMethod();

        if (mergeMethod == null || mergeMethod.isBlank()) {
            throw new IllegalArgumentException(
                    "Merge method is required"
            );
        }

        mergeMethod = mergeMethod.trim().toLowerCase();

        if (!mergeMethod.equals("merge")
                && !mergeMethod.equals("squash")
                && !mergeMethod.equals("rebase")) {
            throw new IllegalArgumentException(
                    "Merge method must be merge, squash, or rebase"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put("merge_method", mergeMethod);

        if (request.getCommitTitle() != null
                && !request.getCommitTitle().isBlank()) {

            requestBody.put(
                    "commit_title",
                    request.getCommitTitle().trim()
            );
        }

        if (request.getCommitMessage() != null
                && !request.getCommitMessage().isBlank()) {

            requestBody.put(
                    "commit_message",
                    request.getCommitMessage().trim()
            );
        }

        Map<?, ?> response =
                restClient.method(HttpMethod.PUT)
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}/pulls/{pullNumber}/merge",
                                owner,
                                repo,
                                pullNumber
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub merge response was empty"
            );
        }

        GitHubPullRequestMergeResponse result =
                new GitHubPullRequestMergeResponse();

        Object merged = response.get("merged");

        if (merged instanceof Boolean) {
            result.setMerged((Boolean) merged);
        }

        Object message = response.get("message");

        if (message != null) {
            result.setMessage(message.toString());
        }

        Object sha = response.get("sha");

        if (sha != null) {
            result.setSha(sha.toString());
        }

        return result;
    }
    public GitHubPullRequestResponse updatePullRequest(
            User currentUser,
            String fullName,
            Long pullNumber,
            GitHubPullRequestUpdateRequest request
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Pull request update request is required"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        // ========================================================
        // GET CURRENT PULL REQUEST
        // ========================================================

        Map<?, ?> currentPullRequest =
                restClient.get()
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}/pulls/{pullNumber}",
                                owner,
                                repo,
                                pullNumber
                        )
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (currentPullRequest == null) {
            throw new RuntimeException(
                    "GitHub pull request response was empty"
            );
        }

        // ========================================================
        // CURRENT DRAFT STATE
        // ========================================================

        boolean currentDraft = false;

        Object currentDraftValue =
                currentPullRequest.get("draft");

        if (currentDraftValue instanceof Boolean value) {
            currentDraft = value;
        }

        // ========================================================
        // REST UPDATE
        //
        // Draft is intentionally NOT sent here.
        // ========================================================

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        if (request.getTitle() != null
                && !request.getTitle().isBlank()) {

            requestBody.put(
                    "title",
                    request.getTitle().trim()
            );
        }

        if (request.getDescription() != null) {

            requestBody.put(
                    "body",
                    request.getDescription()
            );
        }

        if (request.getBaseBranch() != null
                && !request.getBaseBranch().isBlank()) {

            requestBody.put(
                    "base",
                    request.getBaseBranch().trim()
            );
        }

        if (request.getState() != null
                && !request.getState().isBlank()) {

            String state =
                    request.getState().trim().toLowerCase();

            if (!state.equals("open")
                    && !state.equals("closed")) {

                throw new IllegalArgumentException(
                        "Pull request state must be open or closed"
                );
            }

            requestBody.put(
                    "state",
                    state
            );
        }

        if (!requestBody.isEmpty()) {

            Map<?, ?> response =
                    restClient.method(HttpMethod.PATCH)
                            .uri(
                                    GITHUB_API
                                            + "/repos/{owner}/{repo}/pulls/{pullNumber}",
                                    owner,
                                    repo,
                                    pullNumber
                            )
                            .contentType(
                                    MediaType.APPLICATION_JSON
                            )
                            .accept(
                                    MediaType.valueOf(
                                            "application/vnd.github+json"
                                    )
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .body(requestBody)
                            .retrieve()
                            .body(Map.class);

            if (response == null) {
                throw new RuntimeException(
                        "GitHub pull request update response was empty"
                );
            }
        }

        // ========================================================
        // DRAFT / READY FOR REVIEW
        //
        // GitHub REST does not support changing draft status.
        // GitHub GraphQL is used for this operation.
        // ========================================================

        if (request.getDraft() != null
                && request.getDraft() != currentDraft) {

            Object nodeIdValue =
                    currentPullRequest.get("node_id");

            if (nodeIdValue == null
                    || nodeIdValue.toString().isBlank()) {

                throw new RuntimeException(
                        "GitHub pull request node_id was not returned"
                );
            }

            String pullRequestNodeId =
                    nodeIdValue.toString();

            String mutation;

            if (request.getDraft()) {

                mutation =
                        "mutation($input: ConvertPullRequestToDraftInput!) "
                                + "{ "
                                + "convertPullRequestToDraft(input: $input) "
                                + "{ "
                                + "pullRequest { id isDraft } "
                                + "} "
                                + "}";

            } else {

                mutation =
                        "mutation($input: MarkPullRequestReadyForReviewInput!) "
                                + "{ "
                                + "markPullRequestReadyForReview(input: $input) "
                                + "{ "
                                + "pullRequest { id isDraft } "
                                + "} "
                                + "}";
            }

            Map<String, Object> input =
                    new java.util.HashMap<>();

            input.put(
                    "pullRequestId",
                    pullRequestNodeId
            );

            Map<String, Object> variables =
                    new java.util.HashMap<>();

            variables.put(
                    "input",
                    input
            );

            Map<String, Object> graphqlBody =
                    new java.util.HashMap<>();

            graphqlBody.put(
                    "query",
                    mutation
            );

            graphqlBody.put(
                    "variables",
                    variables
            );

            Map<?, ?> graphqlResponse =
                    restClient.post()
                            .uri(
                                    "https://api.github.com/graphql"
                            )
                            .contentType(
                                    MediaType.APPLICATION_JSON
                            )
                            .accept(
                                    MediaType.APPLICATION_JSON
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .body(graphqlBody)
                            .retrieve()
                            .body(Map.class);

            if (graphqlResponse == null) {
                throw new RuntimeException(
                        "GitHub GraphQL returned an empty response"
                );
            }

            // ====================================================
            // CHECK GRAPHQL ERRORS
            // ====================================================

            Object errors =
                    graphqlResponse.get("errors");

            if (errors instanceof List<?> errorList
                    && !errorList.isEmpty()) {

                throw new RuntimeException(
                        "GitHub draft status update failed: "
                                + errorList
                );
            }
        }

        // ========================================================
        // GET FINAL STATE FROM GITHUB
        // ========================================================

        return getPullRequest(
                currentUser,
                fullName,
                pullNumber
        );
    }
    public GitHubPullRequestReviewResponse createPullRequestReview(
            User currentUser,
            String fullName,
            Long pullNumber,
            GitHubPullRequestReviewRequest request
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Pull request review request is required"
            );
        }

        String event = request.getEvent();

        if (event == null || event.isBlank()) {
            throw new IllegalArgumentException(
                    "Review event is required"
            );
        }

        event = event.trim().toUpperCase();

        if (!event.equals("APPROVE")
                && !event.equals("REQUEST_CHANGES")
                && !event.equals("COMMENT")) {

            throw new IllegalArgumentException(
                    "Review event must be APPROVE, REQUEST_CHANGES, or COMMENT"
            );
        }

        if ((event.equals("REQUEST_CHANGES")
                || event.equals("COMMENT"))
                && (request.getBody() == null
                || request.getBody().isBlank())) {

            throw new IllegalArgumentException(
                    "Review body is required for "
                            + event
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        if (request.getCommitId() != null
                && !request.getCommitId().isBlank()) {

            requestBody.put(
                    "commit_id",
                    request.getCommitId().trim()
            );
        }

        if (request.getBody() != null) {
            requestBody.put(
                    "body",
                    request.getBody()
            );
        }

        requestBody.put("event", event);

        if (request.getComments() != null
                && !request.getComments().isEmpty()) {

            List<Map<String, Object>> comments =
                    new ArrayList<>();

            for (
                    GitHubPullRequestReviewCommentRequest comment
                    : request.getComments()
            ) {

                if (comment == null) {
                    continue;
                }

                if (comment.getPath() == null
                        || comment.getPath().isBlank()) {

                    throw new IllegalArgumentException(
                            "Review comment path is required"
                    );
                }

                if (comment.getBody() == null
                        || comment.getBody().isBlank()) {

                    throw new IllegalArgumentException(
                            "Review comment body is required"
                    );
                }

                Map<String, Object> commentBody =
                        new java.util.HashMap<>();

                commentBody.put(
                        "path",
                        comment.getPath().trim()
                );

                commentBody.put(
                        "body",
                        comment.getBody()
                );

                // ========================================================
// GITHUB MODERN LINE-BASED REVIEW COMMENT
// ========================================================

                if (comment.getLine() != null) {

                    /*
                     * GitHub's current API uses:
                     *
                     * line = actual file line
                     * side = LEFT or RIGHT
                     *
                     * We intentionally do NOT send "position" when
                     * line-based commenting is being used.
                     */

                    commentBody.put(
                            "line",
                            comment.getLine()
                    );

                    String side =
                            comment.getSide() == null
                                    || comment.getSide().isBlank()
                                    ? "RIGHT"
                                    : comment.getSide()
                                    .trim()
                                    .toUpperCase();

                    if (!side.equals("LEFT")
                            && !side.equals("RIGHT")) {

                        throw new IllegalArgumentException(
                                "Review comment side must be LEFT or RIGHT"
                        );
                    }

                    commentBody.put(
                            "side",
                            side
                    );

                    if (comment.getStartLine() != null) {

                        commentBody.put(
                                "start_line",
                                comment.getStartLine()
                        );

                        String startSide =
                                comment.getStartSide() == null
                                        || comment.getStartSide().isBlank()
                                        ? side
                                        : comment.getStartSide()
                                        .trim()
                                        .toUpperCase();

                        if (!startSide.equals("LEFT")
                                && !startSide.equals("RIGHT")) {

                            throw new IllegalArgumentException(
                                    "Review comment start side must be LEFT or RIGHT"
                            );
                        }

                        commentBody.put(
                                "start_side",
                                startSide
                        );
                    }

                } else if (comment.getPosition() != null) {

                    /*
                     * Legacy fallback.
                     *
                     * Keep position support only when no line was supplied.
                     */
                    commentBody.put(
                            "position",
                            comment.getPosition()
                    );
                }

                comments.add(commentBody);
            }

            if (!comments.isEmpty()) {
                requestBody.put("comments", comments);
            }
        }

        Map<?, ?> response =
                restClient.post()
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}"
                                        + "/pulls/{pullNumber}/reviews",
                                owner,
                                repo,
                                pullNumber
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub pull request review response was empty"
            );
        }

        return mapPullRequestReview(response);
    }
    private GitHubPullRequestReviewResponse mapPullRequestReview(
            Map<?, ?> review
    ) {
        GitHubPullRequestReviewResponse response =
                new GitHubPullRequestReviewResponse();

        Object id = review.get("id");

        if (id instanceof Number) {
            response.setId(((Number) id).longValue());
        }

        Object state = review.get("state");

        if (state != null) {
            response.setState(state.toString());
        }

        Object body = review.get("body");

        if (body != null) {
            response.setBody(body.toString());
        }

        Object htmlUrl = review.get("html_url");

        if (htmlUrl != null) {
            response.setHtmlUrl(htmlUrl.toString());
        }

        Object commitId = review.get("commit_id");

        if (commitId != null) {
            response.setCommitId(commitId.toString());
        }

        Object submittedAt = review.get("submitted_at");

        if (submittedAt != null) {
            response.setSubmittedAt(
                    submittedAt.toString()
            );
        }

        Object userObject = review.get("user");

        if (userObject instanceof Map<?, ?> user) {

            Object login = user.get("login");

            if (login != null) {
                response.setAuthorLogin(
                        login.toString()
                );
            }

            Object avatarUrl = user.get("avatar_url");

            if (avatarUrl != null) {
                response.setAuthorAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        return response;
    }
    public List<GitHubPullRequestReviewResponse> getPullRequestReviews(
            User currentUser,
            String fullName,
            Long pullNumber
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        List<GitHubPullRequestReviewResponse> reviews =
                new ArrayList<>();

        int currentPage = 1;
        int perPage = 100;

        while (true) {

            final int page = currentPage;

            List<Map<String, Object>> pageResponse =
                    restClient.get()
                            .uri(
                                    GITHUB_API
                                            + "/repos/{owner}/{repo}"
                                            + "/pulls/{pullNumber}/reviews"
                                            + "?per_page={perPage}"
                                            + "&page={page}",
                                    owner,
                                    repo,
                                    pullNumber,
                                    perPage,
                                    page
                            )
                            .accept(
                                    MediaType.valueOf(
                                            "application/vnd.github+json"
                                    )
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (pageResponse == null || pageResponse.isEmpty()) {
                break;
            }

            for (Map<String, Object> review : pageResponse) {
                reviews.add(
                        mapPullRequestReview(review)
                );
            }

            if (pageResponse.size() < perPage) {
                break;
            }

            currentPage++;
        }

        return reviews;
    }
    public List<GitHubPullRequestFileResponse> getPullRequestFiles(
            User currentUser,
            String fullName,
            Long pullNumber
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (pullNumber == null || pullNumber <= 0) {
            throw new IllegalArgumentException(
                    "Pull request number must be greater than zero"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        List<GitHubPullRequestFileResponse> files =
                new ArrayList<>();

        int currentPage = 1;
        int perPage = 100;

        while (true) {

            final int page = currentPage;

            List<Map<String, Object>> pageResponse =
                    restClient.get()
                            .uri(
                                    GITHUB_API
                                            + "/repos/{owner}/{repo}"
                                            + "/pulls/{pullNumber}/files"
                                            + "?per_page={perPage}"
                                            + "&page={page}",
                                    owner,
                                    repo,
                                    pullNumber,
                                    perPage,
                                    page
                            )
                            .accept(
                                    MediaType.valueOf(
                                            "application/vnd.github+json"
                                    )
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (pageResponse == null || pageResponse.isEmpty()) {
                break;
            }

            for (Map<String, Object> file : pageResponse) {
                files.add(mapPullRequestFile(file));
            }

            if (pageResponse.size() < perPage) {
                break;
            }

            currentPage++;
        }

        return files;
    }
    private GitHubPullRequestFileResponse mapPullRequestFile(
            Map<?, ?> file
    ) {
        GitHubPullRequestFileResponse response =
                new GitHubPullRequestFileResponse();

        Object sha = file.get("sha");

        if (sha != null) {
            response.setSha(sha.toString());
        }

        Object filename = file.get("filename");

        if (filename != null) {
            response.setFilename(filename.toString());
        }

        Object status = file.get("status");

        if (status != null) {
            response.setStatus(status.toString());
        }

        Object additions = file.get("additions");

        if (additions instanceof Number) {
            response.setAdditions(
                    ((Number) additions).intValue()
            );
        }

        Object deletions = file.get("deletions");

        if (deletions instanceof Number) {
            response.setDeletions(
                    ((Number) deletions).intValue()
            );
        }

        Object changes = file.get("changes");

        if (changes instanceof Number) {
            response.setChanges(
                    ((Number) changes).intValue()
            );
        }

        Object blobUrl = file.get("blob_url");

        if (blobUrl != null) {
            response.setBlobUrl(blobUrl.toString());
        }

        Object rawUrl = file.get("raw_url");

        if (rawUrl != null) {
            response.setRawUrl(rawUrl.toString());
        }

        Object contentsUrl = file.get("contents_url");

        if (contentsUrl != null) {
            response.setContentsUrl(contentsUrl.toString());
        }

        Object patch = file.get("patch");

        if (patch != null) {
            response.setPatch(patch.toString());
        }

        return response;
    }
    public GitHubIssueResponse createIssue(
            User currentUser,
            String fullName,
            GitHubIssueCreateRequest request
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (request == null) {
            throw new IllegalArgumentException(
                    "Issue request is required"
            );
        }

        if (request.getTitle() == null
                || request.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Issue title is required"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        requestBody.put(
                "title",
                request.getTitle().trim()
        );

        if (request.getDescription() != null) {
            requestBody.put(
                    "body",
                    request.getDescription()
            );
        }

        if (request.getLabels() != null
                && !request.getLabels().isEmpty()) {
            requestBody.put(
                    "labels",
                    request.getLabels()
            );
        }

        Map<?, ?> response =
                restClient.post()
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}/issues",
                                owner,
                                repo
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub issue response was empty"
            );
        }

        return mapIssue(response);
    }
    public List<GitHubIssueResponse> getIssues(
            User currentUser,
            String fullName,
            String state
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        String requestedState =
                state == null || state.isBlank()
                        ? "open"
                        : state.trim().toLowerCase();

        if (!requestedState.equals("open")
                && !requestedState.equals("closed")
                && !requestedState.equals("all")) {

            throw new IllegalArgumentException(
                    "Issue state must be open, closed, or all"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        List<GitHubIssueResponse> issues =
                new ArrayList<>();

        int currentPage = 1;
        int perPage = 100;

        while (true) {

            final int page = currentPage;

            List<Map<String, Object>> pageResponse =
                    restClient.get()
                            .uri(
                                    GITHUB_API
                                            + "/repos/{owner}/{repo}/issues"
                                            + "?state={state}"
                                            + "&sort=created"
                                            + "&direction=desc"
                                            + "&per_page={perPage}"
                                            + "&page={page}",
                                    owner,
                                    repo,
                                    requestedState,
                                    perPage,
                                    page
                            )
                            .accept(
                                    MediaType.valueOf(
                                            "application/vnd.github+json"
                                    )
                            )
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    "Bearer " + accessToken
                            )
                            .header(
                                    "X-GitHub-Api-Version",
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(List.class);

            if (pageResponse == null
                    || pageResponse.isEmpty()) {
                break;
            }

            for (Map<String, Object> issue : pageResponse) {

                /*
                 * GitHub's repository issues endpoint can also
                 * return pull requests because PRs are issues
                 * in GitHub's data model.
                 *
                 * We only want actual issues here.
                 */
                if (issue.get("pull_request") != null) {
                    continue;
                }

                issues.add(mapIssue(issue));
            }

            if (pageResponse.size() < perPage) {
                break;
            }

            currentPage++;
        }

        return issues;
    }
    public GitHubIssueResponse getIssue(
            User currentUser,
            String fullName,
            Long issueNumber
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<?, ?> response =
                restClient.get()
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}"
                                        + "/issues/{issueNumber}",
                                owner,
                                repo,
                                issueNumber
                        )
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub issue response was empty"
            );
        }

        return mapIssue(response);
    }
    public GitHubIssueResponse updateIssue(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueUpdateRequest request
    ) {
        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        validateRepositoryFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Issue update request is required"
            );
        }

        Map<String, Object> requestBody =
                new java.util.HashMap<>();

        if (request.getTitle() != null
                && !request.getTitle().isBlank()) {

            requestBody.put(
                    "title",
                    request.getTitle().trim()
            );
        }

        if (request.getDescription() != null) {
            requestBody.put(
                    "body",
                    request.getDescription()
            );
        }

        if (request.getState() != null
                && !request.getState().isBlank()) {

            String state =
                    request.getState().trim().toLowerCase();

            if (!state.equals("open")
                    && !state.equals("closed")) {

                throw new IllegalArgumentException(
                        "Issue state must be open or closed"
                );
            }

            requestBody.put("state", state);
        }

        if (request.getLabels() != null) {
            requestBody.put(
                    "labels",
                    request.getLabels()
            );
        }

        if (requestBody.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one issue field must be provided"
            );
        }

        String[] repositoryParts =
                fullName.trim().split("/", 2);

        String owner = repositoryParts[0];
        String repo = repositoryParts[1];

        Map<?, ?> response =
                restClient.method(HttpMethod.PATCH)
                        .uri(
                                GITHUB_API
                                        + "/repos/{owner}/{repo}"
                                        + "/issues/{issueNumber}",
                                owner,
                                repo,
                                issueNumber
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .accept(
                                MediaType.valueOf(
                                        "application/vnd.github+json"
                                )
                        )
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken
                        )
                        .header(
                                "X-GitHub-Api-Version",
                                "2026-03-10"
                        )
                        .header(
                                HttpHeaders.USER_AGENT,
                                "DevAI-Hub"
                        )
                        .body(requestBody)
                        .retrieve()
                        .body(Map.class);

        if (response == null) {
            throw new RuntimeException(
                    "GitHub issue update response was empty"
            );
        }

        return mapIssue(response);
    }
    private GitHubIssueResponse mapIssue(
            Map<?, ?> issue
    ) {
        GitHubIssueResponse response =
                new GitHubIssueResponse();

        Object number = issue.get("number");

        if (number instanceof Number) {
            response.setNumber(
                    ((Number) number).longValue()
            );
        }

        Object id = issue.get("id");

        if (id instanceof Number) {
            response.setId(
                    ((Number) id).longValue()
            );
        }

        Object title = issue.get("title");

        if (title != null) {
            response.setTitle(title.toString());
        }

        Object body = issue.get("body");

        if (body != null) {
            response.setDescription(body.toString());
        }

        Object state = issue.get("state");

        if (state != null) {
            response.setState(state.toString());
        }

        Object htmlUrl = issue.get("html_url");

        if (htmlUrl != null) {
            response.setHtmlUrl(htmlUrl.toString());
        }

        Object apiUrl = issue.get("url");

        if (apiUrl != null) {
            response.setApiUrl(apiUrl.toString());
        }

        Object createdAt = issue.get("created_at");

        if (createdAt != null) {
            response.setCreatedAt(
                    createdAt.toString()
            );
        }

        Object updatedAt = issue.get("updated_at");

        if (updatedAt != null) {
            response.setUpdatedAt(
                    updatedAt.toString()
            );
        }

        Object closedAt = issue.get("closed_at");

        if (closedAt != null) {
            response.setClosedAt(
                    closedAt.toString()
            );
        }

        Object userObject = issue.get("user");

        if (userObject instanceof Map<?, ?> user) {

            Object login = user.get("login");

            if (login != null) {
                response.setAuthorLogin(
                        login.toString()
                );
            }

            Object avatarUrl = user.get("avatar_url");

            if (avatarUrl != null) {
                response.setAuthorAvatarUrl(
                        avatarUrl.toString()
                );
            }
        }

        return response;
    }
    public GitHubIssueCommentResponse createIssueComment(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueCommentCreateRequest request
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException("Issue number must be greater than zero");
        }

        if (request == null
                || request.getBody() == null
                || request.getBody().isBlank()) {
            throw new IllegalArgumentException("Comment body is required");
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("body", request.getBody());

        Map<?, ?> response = restClient.post()
                .uri(GITHUB_API + "/repos/{owner}/{repo}/issues/{issueNumber}/comments",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.parseMediaType("application/vnd.github+json"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header("X-GitHub-Api-Version", "2026-03-10")
                .header(HttpHeaders.USER_AGENT, "DevAI-Hub")
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return mapIssueComment(response);
    }
    public List<GitHubIssueCommentResponse> getIssueComments(
            User currentUser,
            String fullName,
            Long issueNumber
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException("Issue number must be greater than zero");
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        List<GitHubIssueCommentResponse> comments = new ArrayList<>();

        int page = 1;

        while (true) {

            final int currentPage = page;

            List<Map<String, Object>> response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("api.github.com")
                            .path("/repos/{owner}/{repo}/issues/{issueNumber}/comments")
                            .queryParam("per_page", 100)
                            .queryParam("page", currentPage)
                            .build(
                                    getOwner(fullName),
                                    getRepository(fullName),
                                    issueNumber
                            ))
                    .accept(MediaType.parseMediaType("application/vnd.github+json"))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .header("X-GitHub-Api-Version", "2026-03-10")
                    .header(HttpHeaders.USER_AGENT, "DevAI-Hub")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (response == null || response.isEmpty()) {
                break;
            }

            for (Map<String, Object> comment : response) {
                comments.add(mapIssueComment(comment));
            }

            if (response.size() < 100) {
                break;
            }

            page++;
        }

        return comments;
    }
    public GitHubIssueCommentResponse updateIssueComment(
            User currentUser,
            String fullName,
            Long commentId,
            GitHubIssueCommentUpdateRequest request
    ) {
        validateFullName(fullName);

        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("Comment ID must be greater than zero");
        }

        if (request == null
                || request.getBody() == null
                || request.getBody().isBlank()) {
            throw new IllegalArgumentException("Comment body is required");
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("body", request.getBody());

        Map<?, ?> response = restClient.method(HttpMethod.PATCH)
                .uri(GITHUB_API + "/repos/{owner}/{repo}/issues/comments/{commentId}",
                        getOwner(fullName),
                        getRepository(fullName),
                        commentId)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.parseMediaType("application/vnd.github+json"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header("X-GitHub-Api-Version", "2026-03-10")
                .header(HttpHeaders.USER_AGENT, "DevAI-Hub")
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return mapIssueComment(response);
    }
    public void deleteIssueComment(
            User currentUser,
            String fullName,
            Long commentId
    ) {
        validateFullName(fullName);

        if (commentId == null || commentId <= 0) {
            throw new IllegalArgumentException("Comment ID must be greater than zero");
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        restClient.method(HttpMethod.DELETE)
                .uri(GITHUB_API + "/repos/{owner}/{repo}/issues/comments/{commentId}",
                        getOwner(fullName),
                        getRepository(fullName),
                        commentId)
                .accept(MediaType.parseMediaType("application/vnd.github+json"))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .header("X-GitHub-Api-Version", "2026-03-10")
                .header(HttpHeaders.USER_AGENT, "DevAI-Hub")
                .retrieve()
                .toBodilessEntity();
    }
    private GitHubIssueCommentResponse mapIssueComment(Map<?, ?> comment) {

        GitHubIssueCommentResponse response =
                new GitHubIssueCommentResponse();

        response.setId(toLong(comment.get("id")));
        response.setBody((String) comment.get("body"));
        response.setHtmlUrl((String) comment.get("html_url"));
        response.setApiUrl((String) comment.get("url"));

        Object userObject = comment.get("user");

        if (userObject instanceof Map<?, ?> user) {
            response.setAuthorLogin((String) user.get("login"));
            response.setAuthorAvatarUrl((String) user.get("avatar_url"));
        }

        response.setCreatedAt((String) comment.get("created_at"));
        response.setUpdatedAt((String) comment.get("updated_at"));

        return response;
    }
    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }

        if (value instanceof Number number) {
            return number.longValue();
        }

        return Long.parseLong(value.toString());
    }
    private void validateFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException(
                    "GitHub repository full name is required"
            );
        }

        String[] parts = fullName.trim().split("/");

        if (parts.length != 2
                || parts[0].isBlank()
                || parts[1].isBlank()) {
            throw new IllegalArgumentException(
                    "GitHub repository must be in owner/repository format"
            );
        }
    }
    private String getOwner(String fullName) {
        validateFullName(fullName);

        return fullName.trim().split("/")[0];
    }
    private String getRepository(String fullName) {
        validateFullName(fullName);

        return fullName.trim().split("/")[1];
    }
    public List<GitHubIssueLabelResponse> getIssueLabels(
            User currentUser,
            String fullName,
            Long issueNumber
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        List<Map<String, Object>> response = restClient.get()
                .uri(GITHUB_API + "/repos/{owner}/{repo}/issues/{issueNumber}/labels",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber)
                .accept(MediaType.parseMediaType("application/vnd.github+json"))
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + accessToken
                )
                .header(
                        "X-GitHub-Api-Version",
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .retrieve()
                .body(
                        new ParameterizedTypeReference<
                                List<Map<String, Object>>
                                >() {}
                );

        if (response == null) {
            return new ArrayList<>();
        }

        return response.stream()
                .map(this::mapIssueLabel)
                .toList();
    }
    public List<GitHubIssueLabelResponse> addIssueLabels(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueLabelsRequest request
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (request == null || request.getLabels() == null) {
            throw new IllegalArgumentException(
                    "Labels list is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("labels", request.getLabels());

        List<Map<String, Object>> response = restClient.post()
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}/labels",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(
                        new ParameterizedTypeReference<
                                List<Map<String, Object>>
                                >() {}
                );

        if (response == null) {
            return new ArrayList<>();
        }

        return response.stream()
                .map(this::mapIssueLabel)
                .toList();
    }
    public List<GitHubIssueLabelResponse> replaceIssueLabels(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueLabelsRequest request
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (request == null || request.getLabels() == null) {
            throw new IllegalArgumentException(
                    "Labels list is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("labels", request.getLabels());

        List<Map<String, Object>> response = restClient.method(HttpMethod.PUT)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}/labels",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(
                        new ParameterizedTypeReference<
                                List<Map<String, Object>>
                                >() {}
                );

        if (response == null) {
            return new ArrayList<>();
        }

        return response.stream()
                .map(this::mapIssueLabel)
                .toList();
    }
    public void removeIssueLabel(
            User currentUser,
            String fullName,
            Long issueNumber,
            String labelName
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (labelName == null || labelName.isBlank()) {
            throw new IllegalArgumentException(
                    "Label name is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        restClient.method(HttpMethod.DELETE)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}/labels/{label}",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber,
                        labelName
                )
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .retrieve()
                .toBodilessEntity();
    }
    private GitHubIssueLabelResponse mapIssueLabel(
            Map<String, Object> label
    ) {
        GitHubIssueLabelResponse response =
                new GitHubIssueLabelResponse();

        response.setId(toLong(label.get("id")));
        response.setName((String) label.get("name"));
        response.setColor((String) label.get("color"));
        response.setDescription(
                (String) label.get("description")
        );

        Object defaultValue = label.get("default");

        if (defaultValue instanceof Boolean booleanValue) {
            response.setDefaultLabel(booleanValue);
        }

        return response;
    }
    public List<GitHubIssueAssigneeResponse> getIssueAssignees(
            User currentUser,
            String fullName,
            Long issueNumber
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<?, ?> issue = restClient.get()
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .retrieve()
                .body(Map.class);

        if (issue == null) {
            return new ArrayList<>();
        }

        Object assigneesObject = issue.get("assignees");

        if (!(assigneesObject instanceof List<?> assignees)) {
            return new ArrayList<>();
        }

        List<GitHubIssueAssigneeResponse> result =
                new ArrayList<>();

        for (Object assigneeObject : assignees) {

            if (assigneeObject instanceof Map<?, ?> assignee) {
                result.add(mapIssueAssignee(assignee));
            }
        }

        return result;
    }
    public List<GitHubIssueAssigneeResponse> addIssueAssignees(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueAssigneesRequest request
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (request == null || request.getAssignees() == null) {
            throw new IllegalArgumentException(
                    "Assignees list is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("assignees", request.getAssignees());

        Map<?, ?> response = restClient.post()
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}/assignees",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            return new ArrayList<>();
        }

        Object assigneesObject = response.get("assignees");

        if (!(assigneesObject instanceof List<?> assignees)) {
            return new ArrayList<>();
        }

        List<GitHubIssueAssigneeResponse> result =
                new ArrayList<>();

        for (Object assigneeObject : assignees) {

            if (assigneeObject instanceof Map<?, ?> assignee) {
                result.add(mapIssueAssignee(assignee));
            }
        }

        return result;
    }
    public List<GitHubIssueAssigneeResponse> replaceIssueAssignees(
            User currentUser,
            String fullName,
            Long issueNumber,
            GitHubIssueAssigneesRequest request
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (request == null || request.getAssignees() == null) {
            throw new IllegalArgumentException(
                    "Assignees list is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("assignees", request.getAssignees());

        Map<?, ?> response = restClient.method(HttpMethod.PATCH)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        if (response == null) {
            return new ArrayList<>();
        }

        Object assigneesObject = response.get("assignees");

        if (!(assigneesObject instanceof List<?> assignees)) {
            return new ArrayList<>();
        }

        List<GitHubIssueAssigneeResponse> result =
                new ArrayList<>();

        for (Object assigneeObject : assignees) {

            if (assigneeObject instanceof Map<?, ?> assignee) {
                result.add(mapIssueAssignee(assignee));
            }
        }

        return result;
    }
    public void removeIssueAssignee(
            User currentUser,
            String fullName,
            Long issueNumber,
            String assignee
    ) {
        validateFullName(fullName);

        if (issueNumber == null || issueNumber <= 0) {
            throw new IllegalArgumentException(
                    "Issue number must be greater than zero"
            );
        }

        if (assignee == null || assignee.isBlank()) {
            throw new IllegalArgumentException(
                    "Assignee login is required"
            );
        }

        String accessToken = githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put(
                "assignees",
                List.of(assignee)
        );

        restClient.method(HttpMethod.DELETE)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/issues/{issueNumber}/assignees",
                        getOwner(fullName),
                        getRepository(fullName),
                        issueNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .toBodilessEntity();
    }
    private GitHubIssueAssigneeResponse mapIssueAssignee(
            Map<?, ?> user
    ) {
        GitHubIssueAssigneeResponse response =
                new GitHubIssueAssigneeResponse();

        response.setId(toLong(user.get("id")));
        response.setLogin((String) user.get("login"));
        response.setName((String) user.get("name"));
        response.setAvatarUrl((String) user.get("avatar_url"));
        response.setHtmlUrl((String) user.get("html_url"));
        response.setType((String) user.get("type"));

        return response;
    }
    public GitHubMilestoneResponse createMilestone(
            User currentUser,
            String fullName,
            GitHubMilestoneCreateRequest request
    ) {
        validateFullName(fullName);

        if (request == null
                || request.getTitle() == null
                || request.getTitle().isBlank()) {
            throw new IllegalArgumentException(
                    "Milestone title is required"
            );
        }

        String state = request.getState();

        if (state != null
                && !state.equalsIgnoreCase("open")
                && !state.equalsIgnoreCase("closed")) {
            throw new IllegalArgumentException(
                    "Milestone state must be open or closed"
            );
        }

        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();

        requestBody.put("title", request.getTitle());

        if (request.getDescription() != null) {
            requestBody.put(
                    "description",
                    request.getDescription()
            );
        }

        if (state != null && !state.isBlank()) {
            requestBody.put(
                    "state",
                    state.toLowerCase()
            );
        }

        if (request.getDueOn() != null
                && !request.getDueOn().isBlank()) {
            requestBody.put(
                    "due_on",
                    request.getDueOn()
            );
        }

        Map<?, ?> response = restClient.post()
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/milestones",
                        getOwner(fullName),
                        getRepository(fullName)
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return mapMilestone(response);
    }
    public List<GitHubMilestoneResponse> getMilestones(
            User currentUser,
            String fullName,
            String state
    ) {
        validateFullName(fullName);

        String requestedState =
                state == null || state.isBlank()
                        ? "open"
                        : state.toLowerCase();

        if (!requestedState.equals("open")
                && !requestedState.equals("closed")
                && !requestedState.equals("all")) {
            throw new IllegalArgumentException(
                    "Milestone state must be open, closed, or all"
            );
        }

        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        List<GitHubMilestoneResponse> milestones =
                new ArrayList<>();

        int page = 1;

        while (true) {

            final int currentPage = page;

            List<Map<String, Object>> response =
                    restClient.get()
                            .uri(
                                    uriBuilder -> uriBuilder
                                            .scheme("https")
                                            .host("api.github.com")
                                            .path(
                                                    "/repos/{owner}/{repo}/milestones"
                                            )
                                            .queryParam(
                                                    "state",
                                                    requestedState
                                            )
                                            .queryParam(
                                                    "per_page",
                                                    100
                                            )
                                            .queryParam(
                                                    "page",
                                                    currentPage
                                            )
                                            .build(
                                                    getOwner(fullName),
                                                    getRepository(fullName)
                                            )
                            )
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
                                    "2026-03-10"
                            )
                            .header(
                                    HttpHeaders.USER_AGENT,
                                    "DevAI-Hub"
                            )
                            .retrieve()
                            .body(
                                    new ParameterizedTypeReference<
                                            List<Map<String, Object>>
                                            >() {}
                            );

            if (response == null || response.isEmpty()) {
                break;
            }

            for (Map<String, Object> milestone : response) {
                milestones.add(mapMilestone(milestone));
            }

            if (response.size() < 100) {
                break;
            }

            page++;
        }

        return milestones;
    }
    public GitHubMilestoneResponse getMilestone(
            User currentUser,
            String fullName,
            Long milestoneNumber
    ) {
        validateFullName(fullName);

        if (milestoneNumber == null || milestoneNumber <= 0) {
            throw new IllegalArgumentException(
                    "Milestone number must be greater than zero"
            );
        }

        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        Map<?, ?> response = restClient.get()
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/milestones/{milestoneNumber}",
                        getOwner(fullName),
                        getRepository(fullName),
                        milestoneNumber
                )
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .retrieve()
                .body(Map.class);

        return mapMilestone(response);
    }
    public GitHubMilestoneResponse updateMilestone(
            User currentUser,
            String fullName,
            Long milestoneNumber,
            GitHubMilestoneUpdateRequest request
    ) {
        validateFullName(fullName);

        if (milestoneNumber == null || milestoneNumber <= 0) {
            throw new IllegalArgumentException(
                    "Milestone number must be greater than zero"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Milestone update request is required"
            );
        }

        if (request.getState() != null
                && !request.getState().equalsIgnoreCase("open")
                && !request.getState().equalsIgnoreCase("closed")) {
            throw new IllegalArgumentException(
                    "Milestone state must be open or closed"
            );
        }

        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        Map<String, Object> requestBody = new HashMap<>();

        if (request.getTitle() != null
                && !request.getTitle().isBlank()) {
            requestBody.put(
                    "title",
                    request.getTitle()
            );
        }

        if (request.getDescription() != null) {
            requestBody.put(
                    "description",
                    request.getDescription()
            );
        }

        if (request.getState() != null
                && !request.getState().isBlank()) {
            requestBody.put(
                    "state",
                    request.getState().toLowerCase()
            );
        }

        if (request.getDueOn() != null) {
            requestBody.put(
                    "due_on",
                    request.getDueOn()
            );
        }

        Map<?, ?> response = restClient.method(HttpMethod.PATCH)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/milestones/{milestoneNumber}",
                        getOwner(fullName),
                        getRepository(fullName),
                        milestoneNumber
                )
                .contentType(MediaType.APPLICATION_JSON)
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        return mapMilestone(response);
    }
    public void deleteMilestone(
            User currentUser,
            String fullName,
            Long milestoneNumber
    ) {
        validateFullName(fullName);

        if (milestoneNumber == null || milestoneNumber <= 0) {
            throw new IllegalArgumentException(
                    "Milestone number must be greater than zero"
            );
        }

        String accessToken =
                githubOAuthService.getAccessToken(currentUser);

        restClient.method(HttpMethod.DELETE)
                .uri(
                        GITHUB_API
                                + "/repos/{owner}/{repo}/milestones/{milestoneNumber}",
                        getOwner(fullName),
                        getRepository(fullName),
                        milestoneNumber
                )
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
                        "2026-03-10"
                )
                .header(
                        HttpHeaders.USER_AGENT,
                        "DevAI-Hub"
                )
                .retrieve()
                .toBodilessEntity();
    }
    private GitHubMilestoneResponse mapMilestone(
            Map<?, ?> milestone
    ) {
        GitHubMilestoneResponse response =
                new GitHubMilestoneResponse();

        response.setId(
                toLong(milestone.get("id"))
        );

        Object number = milestone.get("number");

        if (number instanceof Number numberValue) {
            response.setNumber(
                    numberValue.intValue()
            );
        }

        response.setTitle(
                (String) milestone.get("title")
        );

        response.setDescription(
                (String) milestone.get("description")
        );

        response.setState(
                (String) milestone.get("state")
        );

        response.setHtmlUrl(
                (String) milestone.get("html_url")
        );

        response.setApiUrl(
                (String) milestone.get("url")
        );

        Object creatorObject =
                milestone.get("creator");

        if (creatorObject instanceof Map<?, ?> creator) {
            response.setCreatorLogin(
                    (String) creator.get("login")
            );

            response.setCreatorAvatarUrl(
                    (String) creator.get("avatar_url")
            );
        }

        Object openIssues =
                milestone.get("open_issues");

        if (openIssues instanceof Number value) {
            response.setOpenIssues(
                    value.intValue()
            );
        }

        Object closedIssues =
                milestone.get("closed_issues");

        if (closedIssues instanceof Number value) {
            response.setClosedIssues(
                    value.intValue()
            );
        }

        response.setCreatedAt(
                (String) milestone.get("created_at")
        );

        response.setUpdatedAt(
                (String) milestone.get("updated_at")
        );

        response.setClosedAt(
                (String) milestone.get("closed_at")
        );

        response.setDueOn(
                (String) milestone.get("due_on")
        );

        return response;
    }
}