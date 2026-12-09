package com.devaihub.backend.repository;

import com.devaihub.backend.entity.ChatConversation;
import com.devaihub.backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findByConversationOrderBySentAtAsc(
            ChatConversation conversation
    );

    List<ChatMessage> findByConversationAndReadFalse(
            ChatConversation conversation
    );

    long countByConversationAndReadFalse(
            ChatConversation conversation
    );
}