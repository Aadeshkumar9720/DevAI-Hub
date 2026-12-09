package com.devaihub.backend.services;

import com.devaihub.backend.dto.github.GitHubMilestoneCreateRequest;
import com.devaihub.backend.dto.github.GitHubMilestoneResponse;
import com.devaihub.backend.dto.github.GitHubMilestoneUpdateRequest;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectGitHubRepository;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectGitHubRepositoryRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectGitHubMilestoneService {

    private final ProjectRepository projectRepository;
    private final ProjectGitHubRepositoryRepository
            projectGitHubRepositoryRepository;
    private final GitHubRepositoryService
            gitHubRepositoryService;

    public ProjectGitHubMilestoneService(
            ProjectRepository projectRepository,
            ProjectGitHubRepositoryRepository
                    projectGitHubRepositoryRepository,
            GitHubRepositoryService gitHubRepositoryService
    ) {
        this.projectRepository = projectRepository;
        this.projectGitHubRepositoryRepository =
                projectGitHubRepositoryRepository;
        this.gitHubRepositoryService =
                gitHubRepositoryService;
    }

    @Transactional
    public GitHubMilestoneResponse createMilestone(
            User currentUser,
            Long projectId,
            GitHubMilestoneCreateRequest request
    ) {
        Project project =
                projectRepository.findByIdAndOwner(
                                projectId,
                                currentUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Only the project owner can create GitHub milestones"
                                ));

        ProjectGitHubRepository linkedRepository =
                getLinkedRepository(project);

        return gitHubRepositoryService.createMilestone(
                currentUser,
                linkedRepository.getGithubFullName(),
                request
        );
    }

    @Transactional(readOnly = true)
    public List<GitHubMilestoneResponse> getMilestones(
            User currentUser,
            Long projectId,
            String state
    ) {
        Project project =
                projectRepository.findProjectsForUser(currentUser)
                        .stream()
                        .filter(p -> p.getId().equals(projectId))
                        .findFirst()
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found or access denied"
                                ));

        ProjectGitHubRepository linkedRepository =
                getLinkedRepository(project);

        return gitHubRepositoryService.getMilestones(
                currentUser,
                linkedRepository.getGithubFullName(),
                state
        );
    }

    @Transactional(readOnly = true)
    public GitHubMilestoneResponse getMilestone(
            User currentUser,
            Long projectId,
            Long milestoneNumber
    ) {
        Project project =
                projectRepository.findProjectsForUser(currentUser)
                        .stream()
                        .filter(p -> p.getId().equals(projectId))
                        .findFirst()
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found or access denied"
                                ));

        ProjectGitHubRepository linkedRepository =
                getLinkedRepository(project);

        return gitHubRepositoryService.getMilestone(
                currentUser,
                linkedRepository.getGithubFullName(),
                milestoneNumber
        );
    }

    @Transactional
    public GitHubMilestoneResponse updateMilestone(
            User currentUser,
            Long projectId,
            Long milestoneNumber,
            GitHubMilestoneUpdateRequest request
    ) {
        Project project =
                projectRepository.findByIdAndOwner(
                                projectId,
                                currentUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Only the project owner can update GitHub milestones"
                                ));

        ProjectGitHubRepository linkedRepository =
                getLinkedRepository(project);

        return gitHubRepositoryService.updateMilestone(
                currentUser,
                linkedRepository.getGithubFullName(),
                milestoneNumber,
                request
        );
    }

    @Transactional
    public void deleteMilestone(
            User currentUser,
            Long projectId,
            Long milestoneNumber
    ) {
        Project project =
                projectRepository.findByIdAndOwner(
                                projectId,
                                currentUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Only the project owner can delete GitHub milestones"
                                ));

        ProjectGitHubRepository linkedRepository =
                getLinkedRepository(project);

        gitHubRepositoryService.deleteMilestone(
                currentUser,
                linkedRepository.getGithubFullName(),
                milestoneNumber
        );
    }

    private ProjectGitHubRepository getLinkedRepository(
            Project project
    ) {
        return projectGitHubRepositoryRepository
                .findByProject(project)
                .orElseThrow(() ->
                        new RuntimeException(
                                "GitHub repository is not linked to this project"
                        ));
    }
}