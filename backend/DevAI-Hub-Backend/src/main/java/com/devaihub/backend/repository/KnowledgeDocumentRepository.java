
package com.devaihub.backend.repository;

import com.devaihub.backend.entity.KnowledgeDocument;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KnowledgeDocumentRepository
        extends JpaRepository<KnowledgeDocument, Long> {

    List<KnowledgeDocument>
    findByProject_IdOrderByCreatedAtDesc(Long projectId);

    Optional<KnowledgeDocument>
    findByIdAndProject_Id(Long documentId, Long projectId);

    Optional<KnowledgeDocument>
    findByProject_IdAndChecksum(Long projectId, String checksum);

    boolean existsByProject_IdAndChecksum(
            Long projectId,
            String checksum
    );

    List<KnowledgeDocument>
    findByProject_IdAndIndexingStatus(
            Long projectId,
            KnowledgeDocumentStatus indexingStatus
    );

    long countByProject_Id(Long projectId);

    long countByProject_IdAndIndexingStatus(
            Long projectId,
            KnowledgeDocumentStatus indexingStatus
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT d
        FROM KnowledgeDocument d
        WHERE d.id = :documentId
          AND d.project.id = :projectId
        """)
    Optional<KnowledgeDocument> findForIndexing(
            @Param("documentId") Long documentId,
            @Param("projectId") Long projectId
    );
}
