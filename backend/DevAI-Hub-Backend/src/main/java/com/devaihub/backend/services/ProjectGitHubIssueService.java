package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubIssueCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueResponse;
import com.devaihub.backend.dto.github.GitHubIssueUpdateRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProjectGitHubIssueService {

    private final ProjectRepository projectRepository;

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubIssueService(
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

    public GitHubIssueResponse createIssue(
            User currentUser,
            Long projectId,
            GitHubIssueCreateRequest request
    ) {
        Project project =
                projectRepository.findByIdAndOwner(
                        projectId,
                        currentUser
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or only the project owner can create GitHub issues"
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

        return githubRepositoryService.createIssue(
                currentUser,
                linkedRepository.getGithubFullName(),
                request
        );
    }

    public List<GitHubIssueResponse> getIssues(
            User currentUser,
            Long projectId,
            String state
    ) {
        Project project =
                projectRepository
                        .findProjectsForUser(currentUser)
                        .stream()
                        .filter(projectItem ->
                                projectItem.getId().equals(projectId)
                        )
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

        return githubRepositoryService.getIssues(
                currentUser,
                linkedRepository.getGithubFullName(),
                state
        );
    }

    public GitHubIssueResponse getIssue(
            User currentUser,
            Long projectId,
            Long issueNumber
    ) {
        Project project =
                projectRepository
                        .findProjectsForUser(currentUser)
                        .stream()
                        .filter(projectItem ->
                                projectItem.getId().equals(projectId)
                        )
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

        return githubRepositoryService.getIssue(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber
        );
    }

    public GitHubIssueResponse updateIssue(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueUpdateRequest request
    ) {
        Project project =
                projectRepository.findByIdAndOwner(
                        projectId,
                        currentUser
                ).orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or only the project owner can update GitHub issues"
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

        return githubRepositoryService.updateIssue(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }
}