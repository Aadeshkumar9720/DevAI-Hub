package com.devaihub.backend.dto;

import com.devaihub.backend.entity.TestCase.TestStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ExecuteTestCaseRequest {

    @NotNull(message = "Test status is required")
    private TestStatus status;

    @Size(max = 2000, message = "Actual result cannot exceed 2000 characters")
    private String actualResult;

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }
}