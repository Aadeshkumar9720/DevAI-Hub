package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import com.devaihub.backend.entity.ProjectMember;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

public interface ProjectRepository
        extends JpaRepository<Project, Long> {

    List<Project> findByOwner(User owner);

    Optional<Project> findByIdAndOwner(Long id, User owner);
    @Query("""
    SELECT p
    FROM Project p
    WHERE p.owner = :user
       OR EXISTS (
           SELECT pm
           FROM ProjectMember pm
           WHERE pm.project = p
             AND pm.user = :user
             AND pm.active = true
       )
    """)
    List<Project> findProjectsForUser(
            @Param("user") User user
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT p
    FROM Project p
    WHERE p.id = :projectId
    """)
    Optional<Project> findForKnowledgeUpload(
            @Param("projectId") Long projectId
    );
}