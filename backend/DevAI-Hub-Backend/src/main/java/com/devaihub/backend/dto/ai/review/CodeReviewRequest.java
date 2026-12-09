
package com.devaihub.backend.dto.ai.review;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class CodeReviewRequest {

    @NotBlank(message = "Source code cannot be empty")
    @Size(max = 100000, message = "Source code is too large")
    private String sourceCode;

    @Size(max = 255, message = "File name cannot exceed 255 characters")
    private String fileName;

    @Size(max = 50, message = "Language cannot exceed 50 characters")
    private String language;

    @Positive(message = "Project ID must be positive")
    private Long projectId;

    public CodeReviewRequest() {
    }

    public CodeReviewRequest(
            String sourceCode,
            String fileName,
            String language,
            Long projectId
    ) {
        this.sourceCode = sourceCode;
        this.fileName = fileName;
        this.language = language;
        this.projectId = projectId;
    }

    public String getSourceCode() {
        return sourceCode;
    }

    public void setSourceCode(String sourceCode) {
        this.sourceCode = sourceCode;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }
}
