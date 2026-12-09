package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectMemberRepository
        extends JpaRepository<ProjectMember, Long> {

    List<ProjectMember> findByProject(Project project);

    Optional<ProjectMember> findByProjectAndUser(
            Project project,
            User user
    );

    Optional<ProjectMember> findByProjectAndUserAndActiveTrue(
            Project project,
            User user
    );

    boolean existsByProjectAndUser(
            Project project,
            User user
    );

    void deleteByProjectAndUser(
            Project project,
            User user
    );

}