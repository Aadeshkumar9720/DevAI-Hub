package com.devaihub.backend.controller;

import com.devaihub.backend.dto.CreateTestCaseRequest;
import com.devaihub.backend.dto.ExecuteTestCaseRequest;
import com.devaihub.backend.dto.TestCaseResponse;
import com.devaihub.backend.services.TestCaseService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import com.devaihub.backend.dto.UpdateTestCaseRequest;
@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/test-cases")
public class TestCaseController {

    private final TestCaseService testCaseService;

    public TestCaseController(TestCaseService testCaseService) {
        this.testCaseService = testCaseService;
    }

    // CREATE TEST CASE
    @PostMapping
    public ResponseEntity<TestCaseResponse> createTestCase(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @Valid @RequestBody CreateTestCaseRequest request) {

        return ResponseEntity.ok(
                testCaseService.createTestCase(projectId, taskId, request)
        );
    }

    // GET ALL TEST CASES FOR TASK
    @GetMapping
    public ResponseEntity<List<TestCaseResponse>> getTestCases(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {

        return ResponseEntity.ok(
                testCaseService.getTestCases(projectId, taskId)
        );
    }

    // EXECUTE TEST CASE
    @PatchMapping("/{testCaseId}/execute")
    public ResponseEntity<TestCaseResponse> executeTestCase(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long testCaseId,
            @Valid @RequestBody ExecuteTestCaseRequest request) {

        return ResponseEntity.ok(
                testCaseService.executeTestCase(
                        projectId,
                        testCaseId,
                        request
                )
        );
    }
    // UPDATE TEST CASE DEFINITION
    @PatchMapping("/{testCaseId}")
    public ResponseEntity<TestCaseResponse> updateTestCase(
            @PathVariable Long projectId,
            @PathVariable Long testCaseId,
            @Valid @RequestBody UpdateTestCaseRequest request) {

        return ResponseEntity.ok(
                testCaseService.updateTestCase(
                        projectId,
                        testCaseId,
                        request
                )
        );
    }
    // DELETE TEST CASE
    @DeleteMapping("/{testCaseId}")
    public ResponseEntity<String> deleteTestCase(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long testCaseId) {

        testCaseService.deleteTestCase(
                projectId,
                testCaseId
        );

        return ResponseEntity.ok(
                "Test case deleted successfully"
        );
    }
}