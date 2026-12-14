
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class KnowledgeQuestionAnswerService {

    private static final double MINIMUM_SCORE = 0.30;

    private final AIProjectContextService contextService;

    private final KnowledgeRetrievalService retrievalService;

    private final KnowledgeRagPromptService promptService;

    private final KnowledgeAnswerParser answerParser;

    private final AIProvider aiProvider;

    public KnowledgeQuestionAnswerService(
            AIProjectContextService contextService,
            KnowledgeRetrievalService retrievalService,
            KnowledgeRagPromptService promptService,
            KnowledgeAnswerParser answerParser,
            AIProvider aiProvider
    ) {

        this.contextService = contextService;
        this.retrievalService = retrievalService;
        this.promptService = promptService;
        this.answerParser = answerParser;
        this.aiProvider = aiProvider;
    }

    public KnowledgeAnswerResponse askQuestion(
            Long projectId,
            KnowledgeQuestionRequest request
    ) {

        contextService.getProjectContext(projectId);

        String question =
                request.normalizedQuestion();

        if (question.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Question is required."
            );
        }

        int topK = request.resolvedTopK();

        if (topK < 1 || topK > 10) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid number of knowledge sources."
            );
        }

        KnowledgeSearchRequest searchRequest =
                new KnowledgeSearchRequest(
                        question,
                        topK,
                        MINIMUM_SCORE
                );

        KnowledgeSearchResponse searchResponse =
                retrievalService.search(
                        projectId,
                        searchRequest
                );

        List<KnowledgeSourceResponse> sources =
                searchResponse.results();

        if (sources.isEmpty()) {

            return new KnowledgeAnswerResponse(
                    projectId,
                    question,
                    "The available project knowledge "
                            + "documents do not contain "
                            + "sufficient relevant information "
                            + "to answer this question.",

                    false,
                    0,
                    List.of(),

                    List.of(
                            "No sufficiently relevant "
                                    + "indexed sources were found."
                    ),

                    LocalDateTime.now()
            );
        }

        String prompt = promptService.buildPrompt(
                question,
                request.normalizedInstructions(),
                sources
        );

        KnowledgeAnswerParser.ParsedAnswer parsed =
                generateAnswer(
                        prompt,
                        sources
                );

        Set<String> citedIds =
                Set.copyOf(parsed.citedSourceIds());

        List<KnowledgeSourceResponse> citedSources =
                sources.stream()
                        .filter(source ->
                                citedIds.contains(
                                        source.sourceId()
                                )
                        )
                        .toList();

        // Recheck project access before returning
        // potentially sensitive document content.
        contextService.getProjectContext(projectId);

        return new KnowledgeAnswerResponse(
                projectId,
                question,
                parsed.answer(),
                parsed.sufficientContext(),
                sources.size(),
                citedSources,
                parsed.limitations(),
                LocalDateTime.now()
        );
    }

    private KnowledgeAnswerParser.ParsedAnswer
    generateAnswer(
            String prompt,
            List<KnowledgeSourceResponse> sources
    ) {

        String rawResponse =
                aiProvider.generateResponse(prompt);

        try {

            return answerParser.parse(
                    rawResponse,
                    sources
            );

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().value()
                    != 502) {

                throw exception;
            }

            String retryPrompt = prompt + """

                    IMPORTANT RESPONSE CORRECTION:

                    Return exactly one valid JSON object.

                    Required fields:
                    answer: string
                    sufficientContext: boolean
                    citedSourceIds: array of strings
                    limitations: array of strings

                    Use only supplied source identifiers.

                    Inline citations must exactly match
                    the citedSourceIds array.

                    If sufficientContext is true,
                    include at least one valid citation.

                    If sufficientContext is false,
                    include at least one limitation.

                    Do not return markdown fences.
                    """;

            String retryResponse =
                    aiProvider.generateResponse(
                            retryPrompt
                    );

            return answerParser.parse(
                    retryResponse,
                    sources
            );
        }
    }
}
