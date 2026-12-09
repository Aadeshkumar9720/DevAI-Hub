package com.devaihub.backend.services;

import com.devaihub.backend.dto.NotificationResponse;
import com.devaihub.backend.entity.Notification;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.NotificationRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final NotificationWebSocketService notificationWebSocketService;
    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            ProjectRepository projectRepository,
            NotificationWebSocketService notificationWebSocketService
    ) {

        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.notificationWebSocketService =
                notificationWebSocketService;
    }

    // CREATE NOTIFICATION
    public NotificationResponse createNotification(
            Long userId,
            Long projectId,
            Notification.NotificationType type,
            String title,
            String message,
            String entityType,
            Long entityId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Project project = null;

        if (projectId != null) {
            project = projectRepository.findById(projectId)
                    .orElseThrow(() ->
                            new RuntimeException("Project not found"));
        }

        Notification notification = new Notification();

        notification.setUser(user);
        notification.setProject(project);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setEntityType(entityType);
        notification.setEntityId(entityId);

        Notification savedNotification =
                notificationRepository.save(notification);
        NotificationResponse response =
                new NotificationResponse(savedNotification);

        notificationWebSocketService.sendNotification(
                userId,
                response
        );

        return response;

    }

    // GET ALL NOTIFICATIONS FOR CURRENT USER
    public List<NotificationResponse> getMyNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUserOrderByCreatedAtDesc(currentUser)
                .stream()
                .map(NotificationResponse::new)
                .collect(Collectors.toList());
    }

    // GET UNREAD NOTIFICATIONS
    public List<NotificationResponse> getUnreadNotifications() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .findByUserAndReadFalseOrderByCreatedAtDesc(currentUser)
                .stream()
                .map(NotificationResponse::new)
                .collect(Collectors.toList());
    }

    // GET UNREAD COUNT
    public long getUnreadCount() {

        User currentUser = getCurrentUser();

        return notificationRepository
                .countByUserAndReadFalse(currentUser);
    }

    // MARK NOTIFICATION AS READ
    public NotificationResponse markAsRead(Long notificationId) {

        User currentUser = getCurrentUser();

        Notification notification =
                notificationRepository.findById(notificationId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Notification not found"
                                ));

        // A user can only modify their own notification
        if (!notification.getUser().getId()
                .equals(currentUser.getId())) {

            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only modify your own notifications"
            );
        }

        notification.setRead(true);

        Notification savedNotification =
                notificationRepository.save(notification);

        return new NotificationResponse(savedNotification);
    }


    // GET CURRENT USER
    private User getCurrentUser() {

        String email =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication()
                        .getName();

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Current user not found"
                        ));
    }
}