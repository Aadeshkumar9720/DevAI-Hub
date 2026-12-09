
package com.devaihub.backend.dto.ai.review;

public class CodeReviewFinding {

    private String severity;
    private String category;
    private String title;
    private String fileName;
    private Integer lineNumber;
    private String evidence;
    private String explanation;
    private String recommendation;
    private String suggestedCode;

    public CodeReviewFinding() {
    }

    public CodeReviewFinding(
            String severity,
            String category,
            String title,
            String fileName,
            Integer lineNumber,
            String evidence,
            String explanation,
            String recommendation,
            String suggestedCode
    ) {
        this.severity = severity;
        this.category = category;
        this.title = title;
        this.fileName = fileName;
        this.lineNumber = lineNumber;
        this.evidence = evidence;
        this.explanation = explanation;
        this.recommendation = recommendation;
        this.suggestedCode = suggestedCode;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Integer getLineNumber() {
        return lineNumber;
    }

    public void setLineNumber(Integer lineNumber) {
        this.lineNumber = lineNumber;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public String getSuggestedCode() {
        return suggestedCode;
    }

    public void setSuggestedCode(String suggestedCode) {
        this.suggestedCode = suggestedCode;
    }
}
