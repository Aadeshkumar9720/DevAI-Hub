package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubPullRequestResponse;
import com.devaihub.backend.dto.github.GitHubPullRequestUpdateRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
public class ProjectGitHubPullRequestUpdateService {

    private final ProjectRepository projectRepository;

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubPullRequestUpdateService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository
                    projectGitHubRepositoryRepository,
            GitHubRepositoryService githubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.githubRepositoryService =
                githubRepositoryService;
    }

    public GitHubPullRequestResponse updatePullRequest(
            User currentUser,
            Long projectId,
            Long pullNumber,
            GitHubPullRequestUpdateRequest request
    ) {

        Project project =
                projectRepository.findByIdAndOwner(
                        projectId,
                        currentUser
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or only the project owner can update pull requests"
                        )
                );

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository
                        .findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "No GitHub repository is linked to this project"
                                )
                        );

        return githubRepositoryService.updatePullRequest(
                currentUser,
                linkedRepository.getGithubFullName(),
                pullNumber,
                request
        );
    }
}