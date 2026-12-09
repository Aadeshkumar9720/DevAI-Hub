package com.devaihub.backend.dto;

import com.devaihub.backend.entity.TestCase;

import java.time.LocalDateTime;

public class TestCaseResponse {

    private Long id;

    private Long taskId;
    private String taskTitle;

    private String title;
    private String description;
    private String steps;
    private String expectedResult;
    private String actualResult;

    private String status;

    private Long testerId;
    private String testerName;

    private LocalDateTime createdAt;
    private LocalDateTime executedAt;

    public TestCaseResponse(TestCase testCase) {

        this.id = testCase.getId();

        this.taskId =
                testCase.getTask().getId();

        this.taskTitle =
                testCase.getTask().getTitle();

        this.title =
                testCase.getTitle();

        this.description =
                testCase.getDescription();

        this.steps =
                testCase.getSteps();

        this.expectedResult =
                testCase.getExpectedResult();

        this.actualResult =
                testCase.getActualResult();

        this.status =
                testCase.getStatus().name();

        if (testCase.getTester() != null) {
            this.testerId =
                    testCase.getTester().getId();

            this.testerName =
                    testCase.getTester().getName();
        }

        this.createdAt =
                testCase.getCreatedAt();

        this.executedAt =
                testCase.getExecutedAt();
    }

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public String getTaskTitle() {
        return taskTitle;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getSteps() {
        return steps;
    }

    public String getExpectedResult() {
        return expectedResult;
    }

    public String getActualResult() {
        return actualResult;
    }

    public String getStatus() {
        return status;
    }

    public Long getTesterId() {
        return testerId;
    }

    public String getTesterName() {
        return testerName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getExecutedAt() {
        return executedAt;
    }
}