package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.meeting.AIMeetingAnalysisResponse;
import com.devaihub.backend.dto.ai.projectmanager.ProjectContextResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Iterator;
import java.util.Map;
import java.util.StringJoiner;

@Service
public class AIMeetingResponseParser {

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private static final Set<String> VALID_PRIORITIES =
            Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    public record ParsedReport(
            String summary,
            List<String> discussionPoints,
            List<String> decisions,
            List<AIMeetingAnalysisResponse.ActionItem> actionItems,
            List<AIMeetingAnalysisResponse.SuggestedTask> suggestedTasks,
            List<String> risks,
            List<String> followUpRecommendations,
            List<String> limitations
    ) {}

    public ParsedReport parse(
            String rawResponse,
            ProjectContextResponse context
    ) {

        if (rawResponse == null
                || rawResponse.isBlank()
                || rawResponse.length() > 200000) {

            throw invalidResponse(
                    "Empty or oversized AI response."
            );
        }

        String json = rawResponse.trim();

        // Remove optional Markdown JSON fences.

        if (json.startsWith("```")) {

            json = json.replaceFirst(
                    "(?i)^```(?:json)?\\s*", ""
            ).replaceFirst(
                    "\\s*```$", ""
            ).trim();
        }

        ParsedReport report;

        try {

            JsonNode root = mapper.readTree(json);

            if (!(root instanceof ObjectNode object)) {

                throw invalidResponse(
                        "Expected a JSON object."
                );
            }

            // Normalize textual report sections.

            normalizeTextArray(object, "discussionPoints");
            normalizeTextArray(object, "decisions");
            normalizeTextArray(object, "risks");
            normalizeTextArray(object, "followUpRecommendations");
            normalizeTextArray(object, "limitations");

            // Normalize acceptance criteria in suggested tasks.

            JsonNode suggestedTasks = object.get(
                    "suggestedTasks"
            );

            if (suggestedTasks != null
                    && suggestedTasks.isArray()) {

                for (JsonNode task : suggestedTasks) {

                    if (task instanceof ObjectNode taskObject) {

                        normalizeTextArray(
                                taskObject,
                                "acceptanceCriteria"
                        );
                    }
                }
            }

            report = mapper.treeToValue(
                    object,
                    ParsedReport.class
            );

        } catch (ResponseStatusException exception) {

            throw exception;

        } catch (JsonMappingException exception) {

            throw invalidResponse(
                    "JSON mapping failed: "
                            + exception.getPathReference()
            );

        } catch (Exception exception) {

            throw invalidResponse(
                    "JSON parsing failed: "
                            + exception.getClass().getSimpleName()
            );
        }

        // Validate complete report structure.

        if (report == null
                || !validText(report.summary(), 15000)
                || !validList(report.discussionPoints())
                || !validList(report.decisions())
                || !validList(report.risks())
                || !validList(report.followUpRecommendations())
                || !validList(report.limitations())
                || report.actionItems() == null
                || report.suggestedTasks() == null
                || report.actionItems().size() > 10
                || report.suggestedTasks().size() > 10) {

            throw invalidResponse(
                    "Report structure validation failed."
            );
        }

        // Validate action items.

        for (var item : report.actionItems()) {

            if (item == null
                    || !validText(item.title(), 255)
                    || !validText(item.description(), 5000)
                    || !validPriority(item.priority())
                    || !validDate(item.dueDate())
                    || (item.owner() != null
                    && !validText(item.owner(), 255))) {

                throw invalidResponse(
                        "Action item validation failed."
                );
            }
        }

        // Validate suggested tasks.

        for (var task : report.suggestedTasks()) {

            if (task == null
                    || !validText(task.title(), 255)
                    || !validText(task.description(), 5000)
                    || !validPriority(task.priority())
                    || !validDate(task.dueDate())
                    || !validList(task.acceptanceCriteria())) {

                throw invalidResponse(
                        "Suggested task validation failed."
                );
            }

            // Prevent invalid or external assignee IDs.

            if (task.suggestedAssigneeId() != null) {

                boolean validAssignee = context.members()
                        .stream()
                        .anyMatch(member ->
                                Objects.equals(
                                        member.userId(),
                                        task.suggestedAssigneeId()
                                )
                                        && !"CLIENT".equals(member.role())
                        );

                if (!validAssignee) {

                    throw invalidResponse(
                            "Assignee ID validation failed."
                    );
                }
            }
        }

        return report;
    }

    // Normalize arrays containing textual or structured entries.

    private void normalizeTextArray(
            ObjectNode parent,
            String fieldName
    ) {

        JsonNode value = parent.get(fieldName);

        if (value == null
                || value.isNull()
                || !value.isArray()) {

            return;
        }

        if (value.size() > 10) {

            throw invalidResponse(
                    "Too many entries in " + fieldName
            );
        }

        ArrayNode normalized = mapper.createArrayNode();

        for (JsonNode entry : value) {

            String text;

            if (entry.isTextual()) {

                text = entry.asText().trim();

            } else if (entry.isObject()) {

                text = flattenObject(entry);

            } else {

                throw invalidResponse(
                        "Invalid entry in " + fieldName
                );
            }

            if (!validText(text, 3000)) {

                throw invalidResponse(
                        "Invalid text in " + fieldName
                );
            }

            normalized.add(text);
        }

        parent.set(fieldName, normalized);
    }

    // Preserve structured information as readable text.

    private String flattenObject(JsonNode object) {

        StringJoiner result = new StringJoiner("; ");

        Iterator<Map.Entry<String, JsonNode>> fields =
                object.fields();

        while (fields.hasNext()) {

            Map.Entry<String, JsonNode> field =
                    fields.next();

            JsonNode value = field.getValue();

            if (value == null || value.isNull()) {
                continue;
            }

            String text = value.isValueNode()
                    ? value.asText()
                    : value.toString();

            if (!text.isBlank()) {

                result.add(
                        field.getKey() + ": " + text
                );
            }
        }

        return result.toString();
    }

    public String serialize(ParsedReport report) {

        try {

            return mapper.writeValueAsString(report);

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to serialize meeting report."
            );
        }
    }

    public ParsedReport deserialize(String json) {

        try {

            return mapper.readValue(
                    json,
                    ParsedReport.class
            );

        } catch (Exception exception) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to read saved meeting report."
            );
        }
    }

    private boolean validText(
            String text,
            int maxLength
    ) {

        return text != null
                && !text.isBlank()
                && text.length() <= maxLength;
    }

    private boolean validList(List<String> values) {

        return values != null
                && values.size() <= 10
                && values.stream().allMatch(
                value -> validText(value, 3000)
        );
    }

    private boolean validPriority(String priority) {

        return priority != null
                && VALID_PRIORITIES.contains(priority);
    }

    private boolean validDate(String value) {

        if (value == null) {
            return true;
        }

        if (!value.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return false;
        }

        try {

            LocalDate.parse(value);

            return true;

        } catch (Exception exception) {

            return false;
        }
    }

    private ResponseStatusException invalidResponse(
            String reason
    ) {

        System.err.println(
                "[AI MEETING] " + reason
        );

        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY,
                "AI returned an invalid meeting report. "
                        + "Please try again."
        );
    }
}