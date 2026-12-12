package com.devaihub.backend.dto.ai.projectmanager;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AIProjectManagerRequest(

        @Size(max = 12000)
        String instructions,

        @Positive
        Long taskId,

        @Positive
        Long sprintId,

        @Min(1)
        @Max(20)
        Integer maxSuggestions

) {

    public int suggestionLimit() {
        return maxSuggestions == null
                ? 10
                : maxSuggestions;
    }

    public String normalizedInstructions() {
        return instructions == null
                ? ""
                : instructions.trim();
    }
}