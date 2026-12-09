package com.devaihub.backend.services;

import com.devaihub.backend.dto.AddProjectMemberRequest;
import com.devaihub.backend.dto.ProjectMemberResponse;
import com.devaihub.backend.entity.Notification;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProjectMemberService {

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public ProjectMemberService(
            ProjectRepository projectRepository,
            ProjectMemberRepository memberRepository,
            UserRepository userRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService,
            NotificationService notificationService
    ) {
        this.projectRepository = projectRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }
    @Transactional
    public ProjectMemberResponse addMember(
            Long projectId,
            AddProjectMemberRequest request
    ) {

        User currentUser = getCurrentUser();

        Project project = getAccessibleProject(
                projectId,
                currentUser
        );

        // =========================================================
        // ONLY PROJECT MANAGER CAN ADD MEMBERS
        // =========================================================

        if (!authorizationService.hasRole(
                project,
                currentUser,
                ProjectMember.MemberRole.PROJECT_MANAGER
        )) {

            throw new RuntimeException(
                    "Only project managers can manage project members"
            );
        }

        // =========================================================
        // FIND USER
        // =========================================================

        User memberUser = userRepository
                .findByEmail(request.getEmail())
                .orElseThrow(() ->
                        new RuntimeException(
                                "User with this email does not exist"
                        )
                );

        // =========================================================
        // PROJECT OWNER CHECK
        // =========================================================

        if (project.getOwner().getId().equals(
                memberUser.getId()
        )) {

            throw new RuntimeException(
                    "Project owner is already a project member"
            );
        }

        // =========================================================
        // DUPLICATE MEMBER CHECK
        // =========================================================

        if (memberRepository.existsByProjectAndUser(
                project,
                memberUser
        )) {

            throw new RuntimeException(
                    "User is already a member of this project"
            );
        }

        // =========================================================
        // CREATE MEMBER
        // =========================================================

        ProjectMember member = new ProjectMember();

        member.setProject(project);
        member.setUser(memberUser);
        member.setRole(request.getRole());
        member.setActive(true);

        ProjectMember saved =
                memberRepository.save(member);


        // =========================================================
        // SEND NOTIFICATION TO NEW MEMBER
        // =========================================================

        notificationService.createNotification(
                saved.getUser().getId(),
                project.getId(),
                Notification.NotificationType.MEMBER_ADDED,
                "Added to Project",
                "You have been added to project \""
                        + project.getName()
                        + "\" as "
                        + saved.getRole().name()
                        + " by "
                        + currentUser.getName()
                        + ".",
                "PROJECT",
                project.getId()
        );


        // =========================================================
        // ACTIVITY LOG
        // =========================================================

        activityLogService.log(
                project,
                currentUser,
                "MEMBER_ADDED",
                "MEMBER",
                saved.getUser().getId(),
                currentUser.getName()
                        + " added "
                        + saved.getUser().getName()
                        + " as "
                        + saved.getRole().name(),
                true
        );

        return new ProjectMemberResponse(saved);
    }
    @Transactional
    public List<ProjectMemberResponse> getMembers(
            Long projectId
    ) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(
                        projectId,
                        currentUser
                );

        return memberRepository
                .findByProject(project)
                .stream()
                .map(ProjectMemberResponse::new)
                .toList();
    }
    @Transactional
    public void removeMember(
            Long projectId,
            Long userId
    ) {

        User currentUser = getCurrentUser();

        Project project = getAccessibleProject(
                projectId,
                currentUser
        );

        if (!authorizationService.hasRole(
                project,
                currentUser,
                ProjectMember.MemberRole.PROJECT_MANAGER
        )) {

            throw new RuntimeException(
                    "Only project managers can manage project members"
            );
        }

        User memberUser = userRepository
                .findById(userId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "User not found"
                        )
                );

        ProjectMember member =
                memberRepository
                        .findByProjectAndUser(
                                project,
                                memberUser
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project member not found"
                                )
                        );

        String removedUserName =
                member.getUser().getName();

        Long removedUserId =
                member.getUser().getId();

        String removedRole =
                member.getRole().name();

        memberRepository.delete(member);

        activityLogService.log(
                project,
                currentUser,
                "MEMBER_REMOVED",
                "MEMBER",
                removedUserId,
                currentUser.getName()
                        + " removed "
                        + removedUserName
                        + " from the project ("
                        + removedRole
                        + ")",
                true
        );
    }
    @Transactional
    private Project getAccessibleProject(
            Long projectId,
            User currentUser
    ) {

        return projectRepository
                .findByIdAndOwner(
                        projectId,
                        currentUser
                )
                .orElseGet(() -> {

                    Project project =
                            projectRepository
                                    .findById(projectId)
                                    .orElseThrow(() ->
                                            new RuntimeException(
                                                    "Project not found"
                                            )
                                    );

                    boolean member =
                            memberRepository
                                    .existsByProjectAndUser(
                                            project,
                                            currentUser
                                    );

                    if (!member) {
                        throw new RuntimeException(
                                "Access denied"
                        );
                    }

                    return project;
                });
    }

    @Transactional
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new RuntimeException(
                    "User is not authenticated"
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new RuntimeException(
                                "Authenticated user not found"
                        )
                );
    }
}
