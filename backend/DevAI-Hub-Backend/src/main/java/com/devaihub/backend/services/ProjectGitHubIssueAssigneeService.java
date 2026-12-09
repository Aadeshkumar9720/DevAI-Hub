package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubIssueAssigneeResponse;
import com.devaihub.backend.dto.github.GitHubIssueAssigneesRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectGitHubIssueAssigneeService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository;
    private final GitHubRepositoryService gitHubRepositoryService;

    public ProjectGitHubIssueAssigneeService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository,
            GitHubRepositoryService gitHubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.gitHubRepositoryService = gitHubRepositoryService;
    }

    @Transactional(readOnly = true)
    public List<GitHubIssueAssigneeResponse> getAssignees(
            User currentUser,
            Long projectId,
            Long issueNumber
    ) {
        Project project = projectRepository.findProjectsForUser(currentUser)
                .stream()
                .filter(p -> p.getId().equals(projectId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or access denied"
                        ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.getIssueAssignees(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber
        );
    }

    @Transactional
    public List<GitHubIssueAssigneeResponse> addAssignees(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueAssigneesRequest request
    ) {
        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can add GitHub issue assignees"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.addIssueAssignees(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }

    @Transactional
    public List<GitHubIssueAssigneeResponse> replaceAssignees(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueAssigneesRequest request
    ) {
        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can replace GitHub issue assignees"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.replaceIssueAssignees(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }

    @Transactional
    public void removeAssignee(
            User currentUser,
            Long projectId,
            Long issueNumber,
            String assignee
    ) {
        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can remove GitHub issue assignees"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        gitHubRepositoryService.removeIssueAssignee(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                assignee
        );
    }
}