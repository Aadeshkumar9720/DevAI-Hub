package com.devaihub.backend.dto.ai.meeting;

import jakarta.validation.constraints.Size;

public record AIMeetingAnalysisRequest(

        @Size(max = 3000)
        String instructions

) {

    public String normalizedInstructions() {
        return instructions == null
                ? ""
                : instructions.trim();
    }
}