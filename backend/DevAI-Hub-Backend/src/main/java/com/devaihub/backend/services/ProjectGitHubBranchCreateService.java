package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubBranchCreateRequest;
import com.devaihub.backend.dto.github.GitHubBranchCreateResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectGitHubBranchCreateService {

    private final ProjectRepository projectRepository;

    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;

    private final GitHubRepositoryService
            githubRepositoryService;

    public ProjectGitHubBranchCreateService(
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

    @Transactional(readOnly = true)
    public GitHubBranchCreateResponse createBranch(
            Long projectId,
            GitHubBranchCreateRequest request,
            User currentUser
    ) {

        Project project =
                projectRepository.findProjectsForUser(currentUser)
                        .stream()
                        .filter(
                                p -> p.getId().equals(projectId)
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
                                        "No GitHub repository is linked " +
                                                "to this project"
                                )
                        );

        return githubRepositoryService.createBranch(
                currentUser,
                linkedRepository.getGithubFullName(),
                request
        );
    }
}