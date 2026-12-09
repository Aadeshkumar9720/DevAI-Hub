package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubPullRequestReviewRequest;
import com.devaihub.backend.dto.github.GitHubPullRequestReviewResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;

@Service
public class ProjectGitHubPullRequestReviewService {

    private final ProjectRepository projectRepository;

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubPullRequestReviewService(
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

    public GitHubPullRequestReviewResponse createReview(
            User currentUser,
            Long projectId,
            Long pullNumber,
            GitHubPullRequestReviewRequest request
    ) {

        Project project =
                projectRepository.findByIdAndOwner(
                        projectId,
                        currentUser
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or only the project owner can submit pull request reviews"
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

        return githubRepositoryService.createPullRequestReview(
                currentUser,
                linkedRepository.getGithubFullName(),
                pullNumber,
                request
        );
    }
}