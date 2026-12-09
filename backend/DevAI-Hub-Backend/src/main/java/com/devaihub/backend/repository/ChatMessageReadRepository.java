package com.devaihub.backend.repository;

import com.devaihub.backend.entity.ChatConversation;
import com.devaihub.backend.entity.ChatMessage;
import com.devaihub.backend.entity.ChatMessageRead;
import com.devaihub.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ChatMessageReadRepository
        extends JpaRepository<ChatMessageRead, Long> {

    Optional<ChatMessageRead> findByMessageAndUser(
            ChatMessage message,
            User user
    );

    boolean existsByMessageAndUser(
            ChatMessage message,
            User user
    );

    @Query("""
        SELECT COUNT(m)
        FROM ChatMessage m
        WHERE m.conversation = :conversation
        AND NOT EXISTS (
            SELECT r.id
            FROM ChatMessageRead r
            WHERE r.message = m
            AND r.user = :user
        )
        """)
    long countUnreadMessages(
            @Param("conversation") ChatConversation conversation,
            @Param("user") User user
    );
}