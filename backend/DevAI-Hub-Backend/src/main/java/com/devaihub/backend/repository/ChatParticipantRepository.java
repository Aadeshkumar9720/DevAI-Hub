package com.devaihub.backend.repository;

import com.devaihub.backend.entity.ChatConversation;
import com.devaihub.backend.entity.ChatParticipant;
import com.devaihub.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatParticipantRepository
        extends JpaRepository<ChatParticipant, Long> {

    List<ChatParticipant> findByConversation(
            ChatConversation conversation
    );

    Optional<ChatParticipant> findByConversationAndUser(
            ChatConversation conversation,
            User user
    );

    boolean existsByConversationAndUser(
            ChatConversation conversation,
            User user
    );

    void deleteByConversationAndUser(
            ChatConversation conversation,
            User user
    );

    void deleteByConversation(
            ChatConversation conversation
    );
    boolean existsByConversationIdAndUserId(
            Long conversationId,
            Long userId
    );

    @Query("""
    SELECT cp.conversation
    FROM ChatParticipant cp
    WHERE cp.user = :user
      AND cp.conversation.project = :project
    """)
    List<ChatConversation> findConversationsByProjectAndUser(
            @Param("project") com.devaihub.backend.entity.Project project,
            @Param("user") User user
    );
    @Query("""
    SELECT cp1.conversation
    FROM ChatParticipant cp1
    JOIN ChatParticipant cp2
        ON cp1.conversation = cp2.conversation
    WHERE cp1.user.id = :user1Id
      AND cp2.user.id = :user2Id
      AND cp1.conversation.type = com.devaihub.backend.entity.ChatConversation.ConversationType.DIRECT
    """)
    List<ChatConversation> findDirectConversationsBetweenUsers(
            @Param("user1Id") Long user1Id,
            @Param("user2Id") Long user2Id
    );
}