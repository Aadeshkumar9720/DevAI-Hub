package com.devaihub.backend.services;

import com.devaihub.backend.entity.ActivityLog;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ActivityLogRepository;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogService(
            ActivityLogRepository activityLogRepository
    ) {
        this.activityLogRepository = activityLogRepository;
    }

    public void log(
            Project project,
            User user,
            String action,
            String entityType,
            Long entityId,
            String description,
            boolean successful
    ) {

        ActivityLog activityLog = new ActivityLog();

        activityLog.setProject(project);
        activityLog.setUser(user);
        activityLog.setAction(action);
        activityLog.setEntityType(entityType);
        activityLog.setEntityId(entityId);
        activityLog.setDescription(description);
        activityLog.setSuccessful(successful);

        activityLogRepository.save(activityLog);
    }

    public List<ActivityLog> getProjectActivities(
            Project project
    ) {

        return activityLogRepository
                .findByProjectOrderByCreatedAtDesc(project);
    }
}