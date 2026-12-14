
package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.knowledge
        .KnowledgeSourceResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Locale;

@Service
public class KnowledgeAnswerParser {

    private static final Pattern CITATION_PATTERN =
            Pattern.compile(
                    "\\[\\s*(S\\d+(?:\\s*[,;]\\s*S\\d+)*)\\s*\\]",
                    Pattern.CASE_INSENSITIVE
            );

    private static final Logger log =
            LoggerFactory.getLogger(
                    KnowledgeAnswerParser.class
            );

    private final ObjectMapper objectMapper =
            new ObjectMapper()
                    .enable(
                            DeserializationFeature
                                    .FAIL_ON_TRAILING_TOKENS
                    );

    public record ParsedAnswer(
            String answer,
            boolean sufficientContext,
            List<String> citedSourceIds,
            List<String> limitations
    ) {
    }

    public ParsedAnswer parse(
            String rawResponse,
            List<KnowledgeSourceResponse> sources
    ) {

        if (rawResponse == null
                || rawResponse.isBlank()
                || rawResponse.length() > 100000) {

            throw invalidResponse();
        }

        try {

            String cleaned = cleanResponse(
                    rawResponse
            );

            JsonNode root =
                    objectMapper.readTree(cleaned);

            if (root == null || !root.isObject()) {
                throw invalidResponse();
            }

            JsonNode answerNode = root.get("answer");

            JsonNode contextNode =
                    root.get("sufficientContext");

            if (answerNode == null
                    || !answerNode.isTextual()
                    || contextNode == null
                    || !contextNode.isBoolean()) {

                throw invalidResponse();
            }

            String answer =
                    answerNode.asText().trim();

            if (answer.isBlank()
                    || answer.length() > 20000) {

                throw invalidResponse();
            }

            boolean sufficientContext =
                    contextNode.asBoolean();

            List<String> citedSourceIds =
                    readStringArray(
                            root.get("citedSourceIds"),
                            20,
                            20
                    );

            List<String> limitations =
                    readStringArray(
                            root.get("limitations"),
                            10,
                            2000
                    );

            Set<String> validSourceIds =
                    new HashSet<>();

            for (KnowledgeSourceResponse source
                    : sources) {

                validSourceIds.add(
                        source.sourceId()
                );
            }


            Set<String> declaredCitations =
                    new LinkedHashSet<>();

            for (String sourceId : citedSourceIds) {

                declaredCitations.add(
                        sourceId.trim()
                                .toUpperCase(Locale.ROOT)
                );
            }

            if (!validSourceIds.containsAll(
                    declaredCitations
            )) {

                log.warn(
                        "AI declared an unknown knowledge source."
                );

                throw invalidResponse();
            }

            Set<String> inlineCitations =
                    new LinkedHashSet<>();

            Matcher matcher =
                    CITATION_PATTERN.matcher(answer);

            while (matcher.find()) {

                String citationGroup = matcher.group(1);

                String[] sourceIds =
                        citationGroup.split("\\s*[,;]\\s*");

                for (String rawSourceId : sourceIds) {

                    String sourceId = rawSourceId
                            .trim()
                            .toUpperCase(Locale.ROOT);

                    if (!validSourceIds.contains(sourceId)) {

                        log.warn(
                                "AI referenced an unknown knowledge source."
                        );

                        throw invalidResponse();
                    }

                    inlineCitations.add(sourceId);
                }
            }


            if (!declaredCitations.equals(inlineCitations)) {

                if (inlineCitations.isEmpty()
                        && !declaredCitations.isEmpty()) {

                    log.info(
                            "Using validated answer-level sources: {}",
                            declaredCitations
                    );

                    String references = declaredCitations.stream()
                            .map(sourceId -> "[" + sourceId + "]")
                            .collect(
                                    java.util.stream.Collectors.joining(" ")
                            );

                    answer = answer + "\n\nReferenced sources: "
                            + references;

                    inlineCitations.addAll(declaredCitations);

                } else {

                    log.warn(
                            "Knowledge citation mismatch. "
                                    + "Declared: {}, Inline: {}",
                            declaredCitations,
                            inlineCitations
                    );

                    throw invalidResponse();
                }
            }

            if (sufficientContext
                    && inlineCitations.isEmpty()) {

                throw invalidResponse();
            }

            if (!sufficientContext
                    && limitations.isEmpty()) {

                throw invalidResponse();
            }

            return new ParsedAnswer(
                    answer,
                    sufficientContext,
                    List.copyOf(inlineCitations),
                    List.copyOf(limitations)
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (Exception exception) {

            log.warn(
                    "Knowledge answer parsing exception: {}",
                    exception.getClass().getSimpleName()
            );

            throw invalidResponse();
        }
    }

    private List<String> readStringArray(
            JsonNode node,
            int maximumItems,
            int maximumLength
    ) {

        if (node == null
                || !node.isArray()
                || node.size() > maximumItems) {

            throw invalidResponse();
        }

        List<String> result =
                new ArrayList<>();

        for (JsonNode item : node) {

            if (!item.isTextual()) {
                throw invalidResponse();
            }

            String value =
                    item.asText().trim();

            if (value.isBlank()
                    || value.length() > maximumLength) {

                throw invalidResponse();
            }

            result.add(value);
        }

        return result;
    }

    private String cleanResponse(String response) {

        String cleaned = response.trim();

        if (cleaned.startsWith("```")) {

            cleaned = cleaned.replaceFirst(
                    "(?i)^```(?:json)?\\s*",
                    ""
            );

            cleaned = cleaned.replaceFirst(
                    "\\s*```$",
                    ""
            );
        }

        return cleaned.trim();
    }

    private ResponseStatusException invalidResponse() {

        StackTraceElement caller =
                Thread.currentThread()
                        .getStackTrace()[2];

        log.warn(
                "Knowledge answer validation failed at {}:{}",
                caller.getMethodName(),
                caller.getLineNumber()
        );

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "AI returned an invalid knowledge base response."
        );

    }
}
