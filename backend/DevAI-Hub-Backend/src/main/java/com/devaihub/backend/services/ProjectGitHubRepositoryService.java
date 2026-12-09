package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubRepositoryResponse;
import com.devaihub.backend.dto.github.LinkGitHubRepositoryRequest;
import com.devaihub.backend.dto.github.ProjectGitHubRepositoryResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectGitHubRepositoryService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository;
    private final GitHubRepositoryService githubRepositoryService;

    public ProjectGitHubRepositoryService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository projectGitHubRepositoryRepository,
            GitHubRepositoryService githubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.githubRepositoryService = githubRepositoryService;
    }

    @Transactional
    public ProjectGitHubRepositoryResponse linkRepository(
            Long projectId,
            LinkGitHubRepositoryRequest request,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        if (!project.getOwner().getId().equals(currentUser.getId())) {
            throw new RuntimeException(
                    "Only the project owner can link a GitHub repository"
            );
        }

        GitHubRepositoryResponse githubRepository =
                githubRepositoryService.getRepositoryById(
                        currentUser,
                        request.getGithubRepositoryId(),
                        request.getGithubFullName()
                );

        if (githubRepository.getFullName() == null
                || !githubRepository.getFullName()
                .equalsIgnoreCase(request.getGithubFullName())) {

            throw new RuntimeException(
                    "GitHub repository details do not match"
            );
        }

        ProjectGitHubRepository entity =
                projectGitHubRepositoryRepository
                        .findByProject(project)
                        .orElseGet(ProjectGitHubRepository::new);

        entity.setProject(project);

        entity.setGithubRepositoryId(
                githubRepository.getId()
        );

        entity.setGithubRepositoryName(
                githubRepository.getName()
        );

        entity.setGithubFullName(
                request.getGithubFullName()
        );

        entity.setGithubHtmlUrl(
                githubRepository.getHtmlUrl()
        );

        entity.setGithubCloneUrl(
                githubRepository.getCloneUrl()
        );

        entity.setGithubDefaultBranch(
                githubRepository.getDefaultBranch()
        );

        entity.setGithubPrivate(
                githubRepository.isPrivate()
        );

        entity.setGithubOwnerLogin(
                githubRepository.getOwnerLogin()
        );

        entity.setGithubOwnerAvatarUrl(
                githubRepository.getOwnerAvatarUrl()
        );
        ProjectGitHubRepository saved =
                projectGitHubRepositoryRepository.save(entity);

        return new ProjectGitHubRepositoryResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProjectGitHubRepositoryResponse getLinkedRepository(
            Long projectId,
            User currentUser
    ) {
        Project project = getAccessibleProject(projectId, currentUser);

        ProjectGitHubRepository repository =
                projectGitHubRepositoryRepository
                        .findByProject(project)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "No GitHub repository is linked to this project"
                                )
                        );

        return new ProjectGitHubRepositoryResponse(repository);
    }

    @Transactional
    public void unlinkRepository(
            Long projectId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        if (!project.getOwner().getId().equals(currentUser.getId())) {
            throw new RuntimeException(
                    "Only the project owner can unlink a GitHub repository"
            );
        }

        projectGitHubRepositoryRepository.deleteByProject(project);
    }

    private Project getAccessibleProject(
            Long projectId,
            User currentUser
    ) {
        return projectRepository.findProjectsForUser(currentUser)
                .stream()
                .filter(project -> project.getId().equals(projectId))
                .findFirst()
                .orElseThrow(() ->
                        new RuntimeException(
                                "Project not found or access denied"
                        )
                );
    }
}