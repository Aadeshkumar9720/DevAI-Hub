package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubIssueCommentCreateRequest;
import com.devaihub.backend.dto.github.GitHubIssueCommentResponse;
import com.devaihub.backend.dto.github.GitHubIssueCommentUpdateRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectGitHubIssueCommentService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository;
    private final GitHubRepositoryService gitHubRepositoryService;

    public ProjectGitHubIssueCommentService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository,
            GitHubRepositoryService gitHubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.gitHubRepositoryService = gitHubRepositoryService;
    }

    @Transactional
    public GitHubIssueCommentResponse createComment(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueCommentCreateRequest request
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can create GitHub issue comments"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.createIssueComment(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }

    @Transactional(readOnly = true)
    public List<GitHubIssueCommentResponse> getComments(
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

        return gitHubRepositoryService.getIssueComments(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber
        );
    }

    @Transactional
    public GitHubIssueCommentResponse updateComment(
            User currentUser,
            Long projectId,
            Long commentId,
            GitHubIssueCommentUpdateRequest request
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can update GitHub issue comments"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.updateIssueComment(
                currentUser,
                linkedRepository.getGithubFullName(),
                commentId,
                request
        );
    }

    @Transactional
    public void deleteComment(
            User currentUser,
            Long projectId,
            Long commentId
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can delete GitHub issue comments"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        gitHubRepositoryService.deleteIssueComment(
                currentUser,
                linkedRepository.getGithubFullName(),
                commentId
        );
    }
}