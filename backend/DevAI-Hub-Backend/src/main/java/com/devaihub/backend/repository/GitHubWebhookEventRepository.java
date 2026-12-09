package com.devaihub.backend.repository;

import com.devaihub.backend.entity.GitHubWebhookEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GitHubWebhookEventRepository
        extends JpaRepository<GitHubWebhookEvent, Long> {

    Optional<GitHubWebhookEvent> findByDeliveryId(
            String deliveryId
    );
    Optional<GitHubWebhookEvent> findByIdAndProjectId(
            Long id,
            Long projectId
    );

    boolean existsByDeliveryId(
            String deliveryId
    );

    List<GitHubWebhookEvent>
    findByProjectIdOrderByReceivedAtDesc(
            Long projectId
    );

    Page<GitHubWebhookEvent>
    findByProjectIdOrderByReceivedAtDesc(
            Long projectId,
            Pageable pageable
    );

    Page<GitHubWebhookEvent>
    findByProjectIdAndEventTypeOrderByReceivedAtDesc(
            Long projectId,
            String eventType,
            Pageable pageable
    );

    Page<GitHubWebhookEvent>
    findByProjectIdAndProcessedOrderByReceivedAtDesc(
            Long projectId,
            Boolean processed,
            Pageable pageable
    );

    Page<GitHubWebhookEvent>
    findByProjectIdAndEventTypeAndProcessedOrderByReceivedAtDesc(
            Long projectId,
            String eventType,
            Boolean processed,
            Pageable pageable
    );
    long countByProjectId(Long projectId);

    long countByProjectIdAndProcessed(
            Long projectId,
            Boolean processed
    );

    long countByProjectIdAndEventType(
            Long projectId,
            String eventType
    );
}