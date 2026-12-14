
package com.devaihub.backend.repository;

import com.devaihub.backend.entity.KnowledgeChunk;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface KnowledgeChunkRepository
        extends JpaRepository<KnowledgeChunk, Long> {

    List<KnowledgeChunk>
    findByDocument_IdAndDocument_Project_IdOrderByChunkIndexAsc(
            Long documentId,
            Long projectId
    );

    @Query("""
            SELECT c
            FROM KnowledgeChunk c
            JOIN FETCH c.document d
            WHERE d.project.id = :projectId
              AND d.indexingStatus = :status
              AND d.embeddingModel = :embeddingModel
              AND c.embeddingDimensions = :dimensions
            ORDER BY c.id
            """)
    List<KnowledgeChunk> findSearchableChunks(
            @Param("projectId") Long projectId,
            @Param("status") KnowledgeDocumentStatus status,
            @Param("embeddingModel") String embeddingModel,
            @Param("dimensions") int dimensions
    );

    long countByDocument_IdAndDocument_Project_Id(
            Long documentId,
            Long projectId
    );

    long countByDocument_Project_Id(Long projectId);

    @Modifying
    @Query("""
            DELETE FROM KnowledgeChunk c
            WHERE c.document.id = :documentId
              AND c.document.project.id = :projectId
            """)
    int deleteDocumentChunks(
            @Param("documentId") Long documentId,
            @Param("projectId") Long projectId
    );
    Page<KnowledgeChunk>
    findByDocument_IdAndDocument_Project_IdOrderByChunkIndexAsc(
            Long documentId,
            Long projectId,
            Pageable pageable
    );
}
