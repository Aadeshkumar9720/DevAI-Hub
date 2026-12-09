package com.devaihub.backend.repository;

import com.devaihub.backend.entity.ActivityLog;
import com.devaihub.backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActivityLogRepository
        extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findByProjectOrderByCreatedAtDesc(
            Project project
    );
    List<ActivityLog> findByProjectIdAndEntityTypeAndEntityIdAndActionOrderByCreatedAtDesc(
            Long projectId,
            String entityType,
            Long entityId,
            String action
    );
}
