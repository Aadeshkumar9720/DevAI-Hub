package com.devaihub.backend.repository;

import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.TaskAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TaskAttachmentRepository
        extends JpaRepository<TaskAttachment, Long> {

    List<TaskAttachment> findByTaskOrderByUploadedAtDesc(Task task);

    Optional<TaskAttachment> findByIdAndTask(
            Long id,
            Task task
    );
}