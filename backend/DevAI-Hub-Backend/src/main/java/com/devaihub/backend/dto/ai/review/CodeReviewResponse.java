
package com.devaihub.backend.dto.ai.review;

import java.util.ArrayList;
import java.util.List;

public class CodeReviewResponse {

    private String overallAssessment;
    private int totalFindings;
    private List<CodeReviewFinding> findings = new ArrayList<>();

    public CodeReviewResponse() {
    }

    public CodeReviewResponse(
            String overallAssessment,
            List<CodeReviewFinding> findings
    ) {
        this.overallAssessment = overallAssessment;
        setFindings(findings);
    }

    public String getOverallAssessment() {
        return overallAssessment;
    }

    public void setOverallAssessment(String overallAssessment) {
        this.overallAssessment = overallAssessment;
    }

    public int getTotalFindings() {
        return totalFindings;
    }

    public void setTotalFindings(int totalFindings) {
        this.totalFindings = totalFindings;
    }

    public List<CodeReviewFinding> getFindings() {
        return findings;
    }

    public void setFindings(List<CodeReviewFinding> findings) {
        this.findings = findings != null
                ? new ArrayList<>(findings)
                : new ArrayList<>();

        this.totalFindings = this.findings.size();
    }
}
