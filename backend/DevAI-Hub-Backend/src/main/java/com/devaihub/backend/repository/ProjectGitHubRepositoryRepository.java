package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectGitHubRepositoryRepository
        extends JpaRepository<ProjectGitHubRepository, Long> {

    Optional<ProjectGitHubRepository> findByProject(Project project);

    Optional<ProjectGitHubRepository> findByProjectId(Long projectId);
    Optional<ProjectGitHubRepository> findByGithubFullName(
            String githubFullName
    );
    List<ProjectGitHubRepository> findByGithubFullNameIgnoreCase(
            String githubFullName
    );

    boolean existsByProject(Project project);

    void deleteByProject(Project project);
}