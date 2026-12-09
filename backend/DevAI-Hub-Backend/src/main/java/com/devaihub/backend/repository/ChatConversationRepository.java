package com.devaihub.backend.repository;

import com.devaihub.backend.entity.ChatConversation;
import com.devaihub.backend.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatConversationRepository
        extends JpaRepository<ChatConversation, Long> {

    List<ChatConversation> findByProject(Project project);
    boolean existsByProjectAndName(
            Project project,
            String name
    );
}