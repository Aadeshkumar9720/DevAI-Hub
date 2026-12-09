package com.devaihub.backend.repository;

import com.devaihub.backend.entity.GitHubOAuthState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GitHubOAuthStateRepository
        extends JpaRepository<GitHubOAuthState, Long> {

    Optional<GitHubOAuthState> findByState(String state);

    void deleteByState(String state);
}