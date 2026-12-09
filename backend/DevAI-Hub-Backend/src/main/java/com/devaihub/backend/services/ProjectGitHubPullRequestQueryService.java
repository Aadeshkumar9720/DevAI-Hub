package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubPullRequestListResponse;
import com.devaihub.backend.dto.github.GitHubPullRequestResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectGitHubPullRequestQueryService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;
    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubPullRequestQueryService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository,
            GitHubRepositoryService githubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.githubRepositoryService = githubRepositoryService;
    }

    public GitHubPullRequestListResponse getPullRequests(
            User currentUser,
            Long projectId,
            String state
    ) {
        Project project = projectRepository
                .findProjectsForUser(currentUser)
                .stream()
                .filter(p -> p.getId().equals(projectId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or access denied"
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

        return githubRepositoryService.getPullRequests(
                currentUser,
                linkedRepository.getGithubFullName(),
                state
        );
    }

    public GitHubPullRequestResponse getPullRequest(
            User currentUser,
            Long projectId,
            Long pullNumber
    ) {
        Project project = projectRepository
                .findProjectsForUser(currentUser)
                .stream()
                .filter(p -> p.getId().equals(projectId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or access denied"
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

        return githubRepositoryService.getPullRequest(
                currentUser,
                linkedRepository.getGithubFullName(),
                pullNumber
        );
    }
}