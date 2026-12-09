package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubPullRequestMergeRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestMergeResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
public class ProjectGitHubPullRequestMergeService {

    private final ProjectRepository projectRepository;

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubPullRequestMergeService(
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

    public GitHubPullRequestMergeResponse mergePullRequest(
            User currentUser,
            Long projectId,
            Long pullNumber,
            GitHubPullRequestMergeRequest request
    ) {

        /*
         * Merging is a project-level write operation.
         * Keep it owner-only, consistent with other
         * GitHub repository write operations.
         */
        Project project =
                projectRepository.findByIdAndOwner(
                        projectId,
                        currentUser
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or only the project owner can merge pull requests"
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

        return githubRepositoryService.mergePullRequest(
                currentUser,
                linkedRepository.getGithubFullName(),
                pullNumber,
                request
        );
    }
}