package com.devaihub.backend.services;

import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class GitHubWebhookProjectMappingService {

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    public GitHubWebhookProjectMappingService(
            ProjectGitHubRepositoryRepository
                    projectGitHubRepositoryRepository
    ) {
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
    }

    public Optional<ProjectGitHubRepository> findMapping(
            String githubFullName
    ) {

        if (githubFullName == null
                || githubFullName.isBlank()) {

            return Optional.empty();
        }

        List<ProjectGitHubRepository> mappings =
                projectGitHubRepositoryRepository
                        .findByGithubFullNameIgnoreCase(
                                githubFullName.trim()
                        );

        if (mappings.isEmpty()) {
            return Optional.empty();
        }

        if (mappings.size() > 1) {

            throw new IllegalStateException(
                    "GitHub repository is linked to multiple "
                            + "DevAI Hub projects: "
                            + githubFullName
            );
        }

        return Optional.of(mappings.get(0));
    }
}