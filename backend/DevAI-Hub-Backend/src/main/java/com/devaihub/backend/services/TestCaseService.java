package com.devaihub.backend.services;

import com.devaihub.backend.dto.CreateTestCaseRequest;
import com.devaihub.backend.dto.TestCaseResponse;
import com.devaihub.backend.entity.*;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.TaskRepository;
import com.devaihub.backend.repository.TestCaseRepository;
import com.devaihub.backend.repository.UserRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDateTime;
import com.devaihub.backend.dto.UpdateTestCaseRequest;
@Service
public class TestCaseService {

    private final TestCaseRepository testCaseRepository;
    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectAuthorizationService authorizationService;
    private final ActivityLogService activityLogService;
    private final NotificationService notificationService;

    public TestCaseService(
            TestCaseRepository testCaseRepository,
            ProjectRepository projectRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ProjectAuthorizationService authorizationService,
            ActivityLogService activityLogService,
            NotificationService notificationService
            ) {

        this.testCaseRepository = testCaseRepository;
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.activityLogService = activityLogService;
        this.notificationService = notificationService;
    }

    // CREATE TEST CASE
    public TestCaseResponse createTestCase(
            Long projectId,
            Long taskId,
            CreateTestCaseRequest request) {

        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new RuntimeException("Task not found in this project"));

        ProjectMember.MemberRole role =
                authorizationService.getRole(project, currentUser);

        // PM and DEVELOPER can create test cases
        if (role != ProjectMember.MemberRole.PROJECT_MANAGER &&
                role != ProjectMember.MemberRole.DEVELOPER) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TEST_CASE_CREATE_DENIED",
                    "TEST_CASE",
                    null,
                    currentUser.getName()
                            + " was denied permission to create a test case for task ID "
                            + taskId,
                    false
            );

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER or DEVELOPER can create test cases"
            );
        }

        TestCase testCase = new TestCase();

        testCase.setTitle(request.getTitle());
        testCase.setDescription(request.getDescription());
        testCase.setSteps(request.getSteps());
        testCase.setExpectedResult(request.getExpectedResult());
        testCase.setTask(task);

        // Newly created test cases start as NOT_RUN
        testCase.setStatus(TestCase.TestStatus.NOT_RUN);

        TestCase savedTestCase = testCaseRepository.save(testCase);

        activityLogService.log(
                project,
                currentUser,
                "TEST_CASE_CREATED",
                "TEST_CASE",
                savedTestCase.getId(),
                currentUser.getName()
                        + " created test case ID "
                        + savedTestCase.getId()
                        + " for task ID "
                        + taskId,
                true
        );

        return new TestCaseResponse(savedTestCase);
    }

    // GET TEST CASES FOR A TASK
    public List<TestCaseResponse> getTestCases(
            Long projectId,
            Long taskId) {

        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        Task task = taskRepository.findByIdAndProject(taskId, project)
                .orElseThrow(() -> new RuntimeException("Task not found in this project"));

        // Any active project member can view test cases
        authorizationService.getRole(project, currentUser);

        return testCaseRepository.findByTask(task)
                .stream()
                .map(TestCaseResponse::new)
                .collect(Collectors.toList());
    }
    // UPDATE TEST CASE DEFINITION
    public TestCaseResponse updateTestCase(
            Long projectId,
            Long testCaseId,
            UpdateTestCaseRequest request) {

        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new RuntimeException("Test case not found"));

        // Make sure the test case belongs to a task in this project
        Task task = testCase.getTask();

        if (!task.getProject().getId().equals(projectId)) {
            throw new RuntimeException(
                    "Test case does not belong to this project"
            );
        }

        ProjectMember.MemberRole role =
                authorizationService.getRole(project, currentUser);

        // Only PM and DEVELOPER can update test case definitions
        if (role != ProjectMember.MemberRole.PROJECT_MANAGER &&
                role != ProjectMember.MemberRole.DEVELOPER) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TEST_CASE_UPDATE_DENIED",
                    "TEST_CASE",
                    testCaseId,
                    currentUser.getName()
                            + " was denied permission to update test case ID "
                            + testCaseId,
                    false
            );

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER or DEVELOPER can update test cases"
            );
        }

        // Update only fields that were provided
        if (request.getTitle() != null) {
            testCase.setTitle(request.getTitle());
        }

        if (request.getDescription() != null) {
            testCase.setDescription(request.getDescription());
        }

        if (request.getSteps() != null) {
            testCase.setSteps(request.getSteps());
        }

        if (request.getExpectedResult() != null) {
            testCase.setExpectedResult(request.getExpectedResult());
        }

        TestCase savedTestCase =
                testCaseRepository.save(testCase);

        activityLogService.log(
                project,
                currentUser,
                "TEST_CASE_UPDATED",
                "TEST_CASE",
                savedTestCase.getId(),
                currentUser.getName()
                        + " updated test case ID "
                        + savedTestCase.getId(),
                true
        );

        return new TestCaseResponse(savedTestCase);
    }
    // DELETE TEST CASE
    public void deleteTestCase(
            Long projectId,
            Long testCaseId) {

        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new RuntimeException("Test case not found"));

        // Make sure the test case belongs to a task in this project
        Task task = testCase.getTask();

        if (!task.getProject().getId().equals(projectId)) {
            throw new RuntimeException(
                    "Test case does not belong to this project"
            );
        }

        ProjectMember.MemberRole role =
                authorizationService.getRole(project, currentUser);

        // Only PROJECT_MANAGER can delete test cases
        if (role != ProjectMember.MemberRole.PROJECT_MANAGER) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TEST_CASE_DELETE_DENIED",
                    "TEST_CASE",
                    testCaseId,
                    currentUser.getName()
                            + " was denied permission to delete test case ID "
                            + testCaseId,
                    false
            );

            throw new AccessDeniedException(
                    "Only PROJECT_MANAGER can delete test cases"
            );
        }

        testCaseRepository.delete(testCase);

        activityLogService.log(
                project,
                currentUser,
                "TEST_CASE_DELETED",
                "TEST_CASE",
                testCaseId,
                currentUser.getName()
                        + " deleted test case ID "
                        + testCaseId,
                true
        );
    }
    // EXECUTE TEST CASE
    @Transactional
    public TestCaseResponse executeTestCase(
            Long projectId,
            Long testCaseId,
            com.devaihub.backend.dto.ExecuteTestCaseRequest request) {
        System.out.println("========== EXECUTE TEST CASE METHOD REACHED ==========");
        User currentUser = getCurrentUser();

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found"));

        TestCase testCase = testCaseRepository.findById(testCaseId)
                .orElseThrow(() -> new RuntimeException("Test case not found"));

        // Make sure the test case belongs to a task in this project
        Task task = testCase.getTask();

        if (!task.getProject().getId().equals(projectId)) {
            throw new RuntimeException("Test case does not belong to this project");
        }

        ProjectMember membership =
                authorizationService.getMembership(project, currentUser);

        ProjectMember.MemberRole role = membership.getRole();


        // Only TESTER can execute test cases
        if (role != ProjectMember.MemberRole.TESTER) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TEST_CASE_EXECUTION_DENIED",
                    "TEST_CASE",
                    testCaseId,
                    currentUser.getName()
                            + " was denied permission to execute test case ID "
                            + testCaseId,
                    false
            );

            throw new AccessDeniedException(
                    "Only TESTER can execute test cases"
            );
        }

        // NOT_RUN is an initial state, not an execution result
        if (request.getStatus() == TestCase.TestStatus.NOT_RUN) {

            activityLogService.log(
                    project,
                    currentUser,
                    "TEST_CASE_EXECUTION_DENIED",
                    "TEST_CASE",
                    testCaseId,
                    currentUser.getName()
                            + " attempted to execute test case ID "
                            + testCaseId
                            + " with invalid status NOT_RUN",
                    false
            );

            throw new IllegalArgumentException(
                    "Execution status must be PASSED, FAILED, or BLOCKED"
            );
        }

        testCase.setStatus(request.getStatus());
        testCase.setActualResult(request.getActualResult());
        testCase.setTester(currentUser);
        testCase.setExecutedAt(LocalDateTime.now());

        TestCase savedTestCase = testCaseRepository.save(testCase);
        Notification.NotificationType notificationType;

        switch (savedTestCase.getStatus()) {
            case PASSED:
                notificationType =
                        Notification.NotificationType.TEST_CASE_PASSED;
                break;

            case FAILED:
                notificationType =
                        Notification.NotificationType.TEST_CASE_FAILED;
                break;

            case BLOCKED:
                notificationType =
                        Notification.NotificationType.TEST_CASE_BLOCKED;
                break;

            default:
                throw new IllegalStateException(
                        "Unexpected test execution status"
                );
        }

        User projectOwner = project.getOwner();

        if (!projectOwner.getId().equals(currentUser.getId())) {

            notificationService.createNotification(
                    projectOwner.getId(),
                    project.getId(),
                    notificationType,
                    "Test Case " + savedTestCase.getStatus().name(),
                    "Test case '" + savedTestCase.getTitle()
                            + "' was executed with status "
                            + savedTestCase.getStatus().name()
                            + " by "
                            + currentUser.getName()
                            + ".",
                    "TEST_CASE",
                    savedTestCase.getId()
            );
        }

        activityLogService.log(
                project,
                currentUser,
                "TEST_CASE_EXECUTED",
                "TEST_CASE",
                savedTestCase.getId(),
                currentUser.getName()
                        + " executed test case ID "
                        + savedTestCase.getId()
                        + " with status "
                        + savedTestCase.getStatus().name(),
                true
        );

        return new TestCaseResponse(savedTestCase);
    }
    // GET CURRENT USER
    private User getCurrentUser() {

        String email = org.springframework.security.core.context.SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Current user not found"));
    }
}