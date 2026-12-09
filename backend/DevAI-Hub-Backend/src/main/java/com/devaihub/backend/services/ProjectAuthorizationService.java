package com.devaihub.backend.services;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectMemberRepository;

import org.springframework.stereotype.Service;

@Service
public class ProjectAuthorizationService {

    private final ProjectMemberRepository memberRepository;

    public ProjectAuthorizationService(
            ProjectMemberRepository memberRepository
    ) {
        this.memberRepository = memberRepository;
    }

    /**
     * Returns true if the user is the owner of the project.
     */
    public boolean isOwner(
            Project project,
            User user
    ) {

        return project.getOwner()
                .getId()
                .equals(user.getId());
    }

    /**
     * Returns the user's project membership.
     */
    public ProjectMember getMembership(
            Project project,
            User user
    ) {

        return memberRepository
                .findByProjectAndUserAndActiveTrue(
                        project,
                        user
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "User is not an active member of this project"
                        )
                );
    }

    /**
     * Returns the user's role in the project.
     */
    public ProjectMember.MemberRole getRole(
            Project project,
            User user
    ) {

        // Project owner has full project-management access.
        if (isOwner(project, user)) {

            return ProjectMember.MemberRole.PROJECT_MANAGER;
        }

        return getMembership(
                project,
                user
        ).getRole();
    }

    /**
     * Checks whether the user has the specified role.
     */
    public boolean hasRole(
            Project project,
            User user,
            ProjectMember.MemberRole role
    ) {

        return getRole(project, user) == role;
    }
}