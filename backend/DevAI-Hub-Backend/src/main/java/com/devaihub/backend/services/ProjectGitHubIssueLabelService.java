package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubIssueLabelResponse;
import com.devaihub.backend.dto.github.GitHubIssueLabelsRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectGitHubIssueLabelService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository;
    private final GitHubRepositoryService gitHubRepositoryService;

    public ProjectGitHubIssueLabelService(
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
    public List<GitHubIssueLabelResponse> getLabels(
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

        return gitHubRepositoryService.getIssueLabels(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber
        );
    }

    @Transactional
    public List<GitHubIssueLabelResponse> addLabels(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueLabelsRequest request
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can add GitHub issue labels"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.addIssueLabels(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }

    @Transactional
    public List<GitHubIssueLabelResponse> replaceLabels(
            User currentUser,
            Long projectId,
            Long issueNumber,
            GitHubIssueLabelsRequest request
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can replace GitHub issue labels"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        return gitHubRepositoryService.replaceIssueLabels(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                request
        );
    }

    @Transactional
    public void removeLabel(
            User currentUser,
            Long projectId,
            Long issueNumber,
            String labelName
    ) {

        Project project = projectRepository.findByIdAndOwner(
                projectId,
                currentUser
        ).orElseThrow(() ->
                new RuntimeException(
                        "Only the project owner can remove GitHub issue labels"
                ));

        ProjectGitHubRepository linkedRepository =
                projectGitHubRepositoryRepository.findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "GitHub repository is not linked to this project"
                                ));

        gitHubRepositoryService.removeIssueLabel(
                currentUser,
                linkedRepository.getGithubFullName(),
                issueNumber,
                labelName
        );
    }
}