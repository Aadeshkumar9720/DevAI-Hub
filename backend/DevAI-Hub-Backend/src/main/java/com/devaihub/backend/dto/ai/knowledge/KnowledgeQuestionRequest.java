package com.devaihub.backend.dto.ai.knowledge;

import jakarta.validation.constraints.*;

public record KnowledgeQuestionRequest(

        @NotBlank(message = "Question is required.")
        @Size(max = 5000)
        String question,

        @Size(max = 2000)
        String instructions,

        @Min(1)
        @Max(10)
        Integer topK

) {

    public String normalizedQuestion() {
        return question == null ? "" : question.trim();
    }

    public String normalizedInstructions() {
        return instructions == null
                ? ""
                : instructions.trim();
    }

    public int resolvedTopK() {
        return topK == null ? 5 : topK;
    }
}