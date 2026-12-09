package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskCommentRepository
        extends JpaRepository<TaskComment, Long> {

    List<TaskComment> findByTaskOrderByCreatedAtAsc(Task task);

    Optional<TaskComment> findByIdAndTask(
            Long id,
            Task task
    );
    void deleteByTask(Task task);
}