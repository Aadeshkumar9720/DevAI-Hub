package com.devaihub.backend.repository;

import com.devaihub.backend.entity.GitHubConnection;
import com.devaihub.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GitHubConnectionRepository
        extends JpaRepository<GitHubConnection, Long> {

    Optional<GitHubConnection> findByUser(User user);

    Optional<GitHubConnection> findByUserId(Long userId);

    Optional<GitHubConnection> findByGithubLogin(
            String githubLogin
    );

    boolean existsByUser(User user);

    void deleteByUser(User user);
}