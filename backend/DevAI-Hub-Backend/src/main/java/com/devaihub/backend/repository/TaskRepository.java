package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.Project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.devaihub.backend.entity.Task.TaskStatus;
import com.devaihub.backend.entity.Task.TaskPriority;
import com.devaihub.backend.entity.User;

public interface TaskRepository
        extends JpaRepository<Task, Long> {

    List<Task> findByProject(Project project);

    List<Task> findBySprint(Sprint sprint);

    Optional<Task> findByIdAndProject(
            Long id,
            Project project
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND (
              LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        ORDER BY t.id DESC
        """)
    List<Task> searchByProjectAndKeyword(
            @Param("project") Project project,
            @Param("keyword") String keyword
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.status = :status
        ORDER BY t.id DESC
        """)
    List<Task> findByProjectAndStatus(
            @Param("project") Project project,
            @Param("status") TaskStatus status
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.priority = :priority
        ORDER BY t.id DESC
        """)
    List<Task> findByProjectAndPriority(
            @Param("project") Project project,
            @Param("priority") TaskPriority priority
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.status = :status
          AND (
              LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        ORDER BY t.id DESC
        """)
    List<Task> searchByProjectKeywordAndStatus(
            @Param("project") Project project,
            @Param("keyword") String keyword,
            @Param("status") TaskStatus status
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.assignedTo = :user
        ORDER BY t.id DESC
        """)
    List<Task> findByProjectAndAssignedTo(
            @Param("project") Project project,
            @Param("user") User user
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.dueDate BETWEEN :startDate AND :endDate
        ORDER BY t.dueDate ASC
        """)
    List<Task> findByProjectAndDueDateBetween(
            @Param("project") Project project,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.dueDate < :today
          AND t.status <> com.devaihub.backend.entity.Task.TaskStatus.DONE
        ORDER BY t.dueDate ASC
        """)
    List<Task> findOverdueTasks(
            @Param("project") Project project,
            @Param("today") LocalDate today
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.sprint = :sprint
        ORDER BY t.id DESC
        """)
    List<Task> findByProjectAndSprint(
            @Param("project") Project project,
            @Param("sprint") Sprint sprint
    );
    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
          AND t.status = :status
          AND t.priority = :priority
          AND (
              LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
              OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
          )
        ORDER BY t.id DESC
        """)
    List<Task> searchByProjectKeywordStatusAndPriority(
            @Param("project") Project project,
            @Param("keyword") String keyword,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority
    );

    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
        ORDER BY t.dueDate ASC
        """)
    List<Task> findByProjectOrderByDueDateAsc(
            @Param("project") Project project
    );

    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
        ORDER BY CASE
            WHEN t.priority = com.devaihub.backend.entity.Task.TaskPriority.CRITICAL THEN 1
            WHEN t.priority = com.devaihub.backend.entity.Task.TaskPriority.HIGH THEN 2
            WHEN t.priority = com.devaihub.backend.entity.Task.TaskPriority.MEDIUM THEN 3
            WHEN t.priority = com.devaihub.backend.entity.Task.TaskPriority.LOW THEN 4
            ELSE 5
        END
        """)
    List<Task> findByProjectOrderByPriority(
            @Param("project") Project project
    );

    @Query("""
        SELECT t
        FROM Task t
        WHERE t.project = :project
        ORDER BY t.createdAt DESC
        """)
    List<Task> findByProjectOrderByCreatedAtDesc(
            @Param("project") Project project
    );

}