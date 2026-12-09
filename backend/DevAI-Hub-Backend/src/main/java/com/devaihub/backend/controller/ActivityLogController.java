package com.devaihub.backend.controller;

import com.devaihub.backend.dto.ActivityLogResponse;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;
import com.devaihub.backend.services.ActivityLogService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/activities")
public class ActivityLogController {

    private final ActivityLogService activityLogService;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;

    public ActivityLogController(
            ActivityLogService activityLogService,
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository
    ) {
        this.activityLogService = activityLogService;
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<ActivityLogResponse> getProjectActivities(
            @PathVariable Long projectId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                projectRepository
                        .findById(projectId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        boolean isOwner =
                project.getOwner()
                        .getId()
                        .equals(currentUser.getId());

        boolean isMember =
                memberRepository
                        .existsByProjectAndUser(
                                project,
                                currentUser
                        );

        if (!isOwner && !isMember) {
            throw new AccessDeniedException(
                    "User does not have access to this project"
            );
        }

        return activityLogService
                .getProjectActivities(project)
                .stream()
                .map(ActivityLogResponse::new)
                .toList();
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "User is not authenticated"
            );
        }

        return userRepository
                .findByEmail(
                        authentication.getName()
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
}