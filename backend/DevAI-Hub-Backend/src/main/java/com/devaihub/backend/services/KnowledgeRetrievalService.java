
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge.*;
import com.devaihub.backend.entity.KnowledgeChunk;
import com.devaihub.backend.entity.KnowledgeDocumentStatus;
import com.devaihub.backend.repository.KnowledgeChunkRepository;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class KnowledgeRetrievalService {

    private static final long MAX_PROJECT_CHUNKS = 5000;

    private final AIProjectContextService contextService;

    private final KnowledgeChunkRepository chunkRepository;

    private final KnowledgeEmbeddingService embeddingService;

    private final KnowledgeSimilarityService similarityService;

    private final ObjectMapper objectMapper =
            new ObjectMapper();

    public KnowledgeRetrievalService(
            AIProjectContextService contextService,
            KnowledgeChunkRepository chunkRepository,
            KnowledgeEmbeddingService embeddingService,
            KnowledgeSimilarityService similarityService
    ) {

        this.contextService = contextService;
        this.chunkRepository = chunkRepository;
        this.embeddingService = embeddingService;
        this.similarityService = similarityService;
    }

    private record RankedChunk(
            KnowledgeChunk chunk,
            double semanticScore,
            double keywordScore,
            double relevanceScore
    ) {
    }

    @Transactional(readOnly = true)
    public KnowledgeSearchResponse search(
            Long projectId,
            KnowledgeSearchRequest request
    ) {

        contextService.getProjectContext(projectId);

        String query = request.normalizedQuery();

        if (query.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Search query is required."
            );
        }

        int topK = request.resolvedTopK();

        double minimumScore =
                request.resolvedMinimumScore();

        if (topK < 1 || topK > 20
                || !Double.isFinite(minimumScore)
                || minimumScore < 0
                || minimumScore > 1) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid retrieval parameters."
            );
        }

        long projectChunks =
                chunkRepository.countByDocument_Project_Id(
                        projectId
                );

        if (projectChunks > MAX_PROJECT_CHUNKS) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Project knowledge base exceeds "
                            + "the current retrieval capacity."
            );
        }

        List<KnowledgeChunk> candidates =
                chunkRepository.findSearchableChunks(
                        projectId,
                        KnowledgeDocumentStatus.INDEXED,
                        embeddingService.getModel(),
                        embeddingService.getDimensions()
                );

        if (candidates.isEmpty()) {

            return new KnowledgeSearchResponse(
                    projectId,
                    query,
                    0,
                    0,
                    List.of()
            );
        }

        double[] queryEmbedding =
                embeddingService.embedQuery(query);

        List<RankedChunk> ranked =
                new ArrayList<>();

        for (KnowledgeChunk chunk : candidates) {

            double[] vector =
                    deserializeEmbedding(
                            chunk.getEmbeddingJson()
                    );

            if (vector == null) {
                continue;
            }

            double semanticScore = Math.max(
                    0.0,
                    similarityService.cosineSimilarity(
                            queryEmbedding,
                            vector
                    )
            );

            double keywordScore =
                    similarityService.keywordSimilarity(
                            query,
                            chunk.getContent()
                    );

            double relevanceScore =
                    similarityService.hybridScore(
                            semanticScore,
                            keywordScore
                    );

            if (relevanceScore >= minimumScore) {

                ranked.add(
                        new RankedChunk(
                                chunk,
                                semanticScore,
                                keywordScore,
                                relevanceScore
                        )
                );
            }
        }

        ranked.sort(
                Comparator
                        .comparingDouble(
                                RankedChunk::relevanceScore
                        )
                        .reversed()
                        .thenComparing(
                                item -> item.chunk().getId()
                        )
        );

        List<KnowledgeSourceResponse> sources =
                new ArrayList<>();

        for (RankedChunk result : ranked) {

            if (sources.size() >= topK) {
                break;
            }

            KnowledgeChunk chunk = result.chunk();

            sources.add(
                    new KnowledgeSourceResponse(
                            "S" + (sources.size() + 1),

                            chunk.getDocument().getId(),

                            chunk.getDocument().getFileName(),

                            chunk.getId(),
                            chunk.getChunkIndex(),
                            chunk.getPageNumber(),

                            chunk.getContent(),

                            round(result.semanticScore()),
                            round(result.keywordScore()),
                            round(result.relevanceScore())
                    )
            );
        }

        return new KnowledgeSearchResponse(
                projectId,
                query,
                candidates.size(),
                sources.size(),
                List.copyOf(sources)
        );
    }

    private double[] deserializeEmbedding(
            String embeddingJson
    ) {

        if (embeddingJson == null
                || embeddingJson.isBlank()) {

            return null;
        }

        try {

            JsonNode node =
                    objectMapper.readTree(embeddingJson);

            if (!node.isArray()
                    || node.size()
                    != embeddingService.getDimensions()) {

                return null;
            }

            double[] vector =
                    new double[node.size()];

            double normSquared = 0.0;

            for (int index = 0;
                 index < node.size();
                 index++) {

                JsonNode value = node.get(index);

                if (!value.isNumber()) {
                    return null;
                }

                double number = value.asDouble();

                if (!Double.isFinite(number)) {
                    return null;
                }

                vector[index] = number;
                normSquared += number * number;
            }

            if (!Double.isFinite(normSquared)
                    || normSquared <= 0.0) {

                return null;
            }

            return vector;

        } catch (Exception exception) {

            return null;
        }
    }

    private double round(double value) {

        return Math.round(value * 10000.0)
                / 10000.0;
    }
}
