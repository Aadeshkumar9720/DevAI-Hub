package com.devaihub.backend.services;

import com.devaihub.backend.dto.SearchResponse;
import com.devaihub.backend.dto.SearchType;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.ProjectMember;
import com.devaihub.backend.entity.Sprint;
import com.devaihub.backend.entity.Task;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.ProjectMemberRepository;
import com.devaihub.backend.repository.ProjectRepository;
import com.devaihub.backend.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class SearchService {

    @PersistenceContext
    private EntityManager entityManager;

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    public SearchService(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository
    ) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
    }

    public List<SearchResponse> search(
            SearchType type,
            String keyword,
            String status,
            String priority,
            Long projectId,
            Long sprintId,
            Long assignedToUserId,
            String dueDateFrom,
            String dueDateTo,
            String startDateFrom,
            String startDateTo,
            String endDateFrom,
            String endDateTo,
            String role
    ) {

        User currentUser = getCurrentUser();

        return switch (type) {

            case PROJECT -> searchProjects(
                    currentUser,
                    keyword,
                    status
            );

            case TASK -> searchTasks(
                    currentUser,
                    keyword,
                    status,
                    priority,
                    projectId,
                    sprintId,
                    assignedToUserId,
                    dueDateFrom,
                    dueDateTo
            );

            case SPRINT -> searchSprints(
                    currentUser,
                    keyword,
                    status,
                    projectId,
                    startDateFrom,
                    startDateTo,
                    endDateFrom,
                    endDateTo
            );

            case USER -> searchUsers(
                    currentUser,
                    keyword,
                    role,
                    projectId
            );
        };
    }

    private List<SearchResponse> searchProjects(
            User currentUser,
            String keyword,
            String status
    ) {

        List<Project> accessibleProjects =
                projectRepository.findProjectsForUser(currentUser);

        if (accessibleProjects.isEmpty()) {
            return Collections.emptyList();
        }

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Project> query =
                cb.createQuery(Project.class);

        Root<Project> root =
                query.from(Project.class);

        List<Predicate> predicates =
                new ArrayList<>();

        predicates.add(
                root.in(accessibleProjects)
        );

        if (keyword != null && !keyword.isBlank()) {

            String searchKeyword =
                    "%" + keyword.trim().toLowerCase() + "%";

            predicates.add(
                    cb.or(
                            cb.like(
                                    cb.lower(root.get("name")),
                                    searchKeyword
                            ),
                            cb.like(
                                    cb.lower(root.get("description")),
                                    searchKeyword
                            )
                    )
            );
        }

        if (status != null && !status.isBlank()) {

            try {

                Project.ProjectStatus projectStatus =
                        Project.ProjectStatus.valueOf(
                                status.toUpperCase()
                        );

                predicates.add(
                        cb.equal(
                                root.get("status"),
                                projectStatus
                        )
                );

            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }
        }

        query.where(
                predicates.toArray(new Predicate[0])
        );

        query.orderBy(
                cb.desc(root.get("updatedAt"))
        );

        TypedQuery<Project> typedQuery =
                entityManager.createQuery(query);

        return typedQuery.getResultList()
                .stream()
                .map(this::toProjectResponse)
                .toList();
    }

    private List<SearchResponse> searchTasks(
            User currentUser,
            String keyword,
            String status,
            String priority,
            Long projectId,
            Long sprintId,
            Long assignedToUserId,
            String dueDateFrom,
            String dueDateTo
    ) {

        List<Project> accessibleProjects =
                projectRepository.findProjectsForUser(currentUser);

        if (accessibleProjects.isEmpty()) {
            return Collections.emptyList();
        }

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Task> query =
                cb.createQuery(Task.class);

        Root<Task> root =
                query.from(Task.class);

        List<Predicate> predicates =
                new ArrayList<>();

        predicates.add(
                root.get("project").in(accessibleProjects)
        );

        if (keyword != null && !keyword.isBlank()) {

            String searchKeyword =
                    "%" + keyword.trim().toLowerCase() + "%";

            predicates.add(
                    cb.or(
                            cb.like(
                                    cb.lower(root.get("title")),
                                    searchKeyword
                            ),
                            cb.like(
                                    cb.lower(root.get("description")),
                                    searchKeyword
                            )
                    )
            );
        }

        if (status != null && !status.isBlank()) {

            try {

                Task.TaskStatus taskStatus =
                        Task.TaskStatus.valueOf(
                                status.toUpperCase()
                        );

                predicates.add(
                        cb.equal(
                                root.get("status"),
                                taskStatus
                        )
                );

            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }
        }

        if (priority != null && !priority.isBlank()) {

            try {

                Task.TaskPriority taskPriority =
                        Task.TaskPriority.valueOf(
                                priority.toUpperCase()
                        );

                predicates.add(
                        cb.equal(
                                root.get("priority"),
                                taskPriority
                        )
                );

            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }
        }

        if (projectId != null) {

            Project project =
                    findAccessibleProject(
                            accessibleProjects,
                            projectId
                    );

            if (project == null) {
                return Collections.emptyList();
            }

            predicates.add(
                    cb.equal(
                            root.get("project"),
                            project
                    )
            );
        }

        if (sprintId != null) {

            predicates.add(
                    cb.equal(
                            root.get("sprint").get("id"),
                            sprintId
                    )
            );
        }

        if (assignedToUserId != null) {

            predicates.add(
                    cb.equal(
                            root.get("assignedTo").get("id"),
                            assignedToUserId
                    )
            );
        }

        LocalDate fromDate =
                parseDate(dueDateFrom);

        LocalDate toDate =
                parseDate(dueDateTo);

        if (fromDate != null) {

            predicates.add(
                    cb.greaterThanOrEqualTo(
                            root.get("dueDate"),
                            fromDate
                    )
            );
        }

        if (toDate != null) {

            predicates.add(
                    cb.lessThanOrEqualTo(
                            root.get("dueDate"),
                            toDate
                    )
            );
        }

        query.where(
                predicates.toArray(new Predicate[0])
        );

        query.orderBy(
                cb.asc(root.get("dueDate")),
                cb.desc(root.get("id"))
        );

        TypedQuery<Task> typedQuery =
                entityManager.createQuery(query);

        return typedQuery.getResultList()
                .stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private List<SearchResponse> searchSprints(
            User currentUser,
            String keyword,
            String status,
            Long projectId,
            String startDateFrom,
            String startDateTo,
            String endDateFrom,
            String endDateTo
    ) {

        List<Project> accessibleProjects =
                projectRepository.findProjectsForUser(currentUser);

        if (accessibleProjects.isEmpty()) {
            return Collections.emptyList();
        }

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<Sprint> query =
                cb.createQuery(Sprint.class);

        Root<Sprint> root =
                query.from(Sprint.class);

        List<Predicate> predicates =
                new ArrayList<>();

        predicates.add(
                root.get("project").in(accessibleProjects)
        );

        if (keyword != null && !keyword.isBlank()) {

            String searchKeyword =
                    "%" + keyword.trim().toLowerCase() + "%";

            predicates.add(
                    cb.or(
                            cb.like(
                                    cb.lower(root.get("name")),
                                    searchKeyword
                            ),
                            cb.like(
                                    cb.lower(root.get("goal")),
                                    searchKeyword
                            )
                    )
            );
        }

        if (status != null && !status.isBlank()) {

            try {

                Sprint.SprintStatus sprintStatus =
                        Sprint.SprintStatus.valueOf(
                                status.toUpperCase()
                        );

                predicates.add(
                        cb.equal(
                                root.get("status"),
                                sprintStatus
                        )
                );

            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }
        }

        if (projectId != null) {

            Project project =
                    findAccessibleProject(
                            accessibleProjects,
                            projectId
                    );

            if (project == null) {
                return Collections.emptyList();
            }

            predicates.add(
                    cb.equal(
                            root.get("project"),
                            project
                    )
            );
        }

        LocalDate startFrom =
                parseDate(startDateFrom);

        LocalDate startTo =
                parseDate(startDateTo);

        LocalDate endFrom =
                parseDate(endDateFrom);

        LocalDate endTo =
                parseDate(endDateTo);

        if (startFrom != null) {

            predicates.add(
                    cb.greaterThanOrEqualTo(
                            root.get("startDate"),
                            startFrom
                    )
            );
        }

        if (startTo != null) {

            predicates.add(
                    cb.lessThanOrEqualTo(
                            root.get("startDate"),
                            startTo
                    )
            );
        }

        if (endFrom != null) {

            predicates.add(
                    cb.greaterThanOrEqualTo(
                            root.get("endDate"),
                            endFrom
                    )
            );
        }

        if (endTo != null) {

            predicates.add(
                    cb.lessThanOrEqualTo(
                            root.get("endDate"),
                            endTo
                    )
            );
        }

        query.where(
                predicates.toArray(new Predicate[0])
        );

        query.orderBy(
                cb.desc(root.get("createdAt"))
        );

        TypedQuery<Sprint> typedQuery =
                entityManager.createQuery(query);

        return typedQuery.getResultList()
                .stream()
                .map(this::toSprintResponse)
                .toList();
    }

    private List<SearchResponse> searchUsers(
            User currentUser,
            String keyword,
            String role,
            Long projectId
    ) {

        CriteriaBuilder cb =
                entityManager.getCriteriaBuilder();

        CriteriaQuery<User> query =
                cb.createQuery(User.class);

        Root<User> root =
                query.from(User.class);

        List<Predicate> predicates =
                new ArrayList<>();

        if (keyword != null && !keyword.isBlank()) {

            String searchKeyword =
                    "%" + keyword.trim().toLowerCase() + "%";

            predicates.add(
                    cb.or(
                            cb.like(
                                    cb.lower(root.get("name")),
                                    searchKeyword
                            ),
                            cb.like(
                                    cb.lower(root.get("email")),
                                    searchKeyword
                            )
                    )
            );
        }

        if (role != null && !role.isBlank()) {

            try {

                User.Role userRole =
                        User.Role.valueOf(
                                role.toUpperCase()
                        );

                predicates.add(
                        cb.equal(
                                root.get("role"),
                                userRole
                        )
                );

            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }
        }

        /*
         * When a project is specified, only return active
         * members of that accessible project.
         */
        if (projectId != null) {

            List<Project> accessibleProjects =
                    projectRepository.findProjectsForUser(
                            currentUser
                    );

            Project project =
                    findAccessibleProject(
                            accessibleProjects,
                            projectId
                    );

            if (project == null) {
                return Collections.emptyList();
            }

            List<ProjectMember> members =
                    projectMemberRepository.findByProject(project);

            List<Long> memberIds =
                    members.stream()
                            .filter(ProjectMember::isActive)
                            .map(member ->
                                    member.getUser().getId()
                            )
                            .distinct()
                            .toList();

            if (memberIds.isEmpty()) {
                return Collections.emptyList();
            }

            predicates.add(
                    root.get("id").in(memberIds)
            );
        }

        /*
         * Without a project filter, restrict users to people
         * who share at least one accessible project with the
         * current user.
         */
        else {

            List<Project> accessibleProjects =
                    projectRepository.findProjectsForUser(
                            currentUser
                    );

            if (accessibleProjects.isEmpty()) {
                return Collections.emptyList();
            }

            List<ProjectMember> allMembers =
                    accessibleProjects.stream()
                            .flatMap(project ->
                                    projectMemberRepository
                                            .findByProject(project)
                                            .stream()
                            )
                            .toList();

            List<Long> memberIds =
                    allMembers.stream()
                            .map(member -> member.getUser().getId())
                            .distinct()
                            .toList();

            /*
             * Always include the authenticated user.
             */
            if (!memberIds.contains(currentUser.getId())) {
                memberIds = new ArrayList<>(memberIds);
                memberIds.add(currentUser.getId());
            }

            predicates.add(
                    root.get("id").in(memberIds)
            );
        }

        query.where(
                predicates.toArray(new Predicate[0])
        );

        query.orderBy(
                cb.asc(root.get("name"))
        );

        TypedQuery<User> typedQuery =
                entityManager.createQuery(query);

        return typedQuery.getResultList()
                .stream()
                .map(this::toUserResponse)
                .toList();
    }

    private Project findAccessibleProject(
            List<Project> projects,
            Long projectId
    ) {

        return projects.stream()
                .filter(project ->
                        project.getId().equals(projectId)
                )
                .findFirst()
                .orElse(null);
    }

    private LocalDate parseDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(value);
        } catch (Exception e) {
            return null;
        }
    }

    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null ||
                authentication.getName() == null) {

            throw new IllegalStateException(
                    "Authenticated user not found"
            );
        }

        return userRepository
                .findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user not found"
                        )
                );
    }

    private SearchResponse toProjectResponse(
            Project project
    ) {

        SearchResponse response =
                new SearchResponse();

        response.setType("PROJECT");
        response.setId(project.getId());
        response.setTitle(project.getName());
        response.setDescription(project.getDescription());
        response.setStatus(
                project.getStatus() != null
                        ? project.getStatus().name()
                        : null
        );

        if (project.getOwner() != null) {

            response.setOwnerId(
                    project.getOwner().getId()
            );

            response.setOwnerName(
                    project.getOwner().getName()
            );
        }

        return response;
    }

    private SearchResponse toTaskResponse(
            Task task
    ) {

        SearchResponse response =
                new SearchResponse();

        response.setType("TASK");
        response.setId(task.getId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());

        if (task.getStatus() != null) {
            response.setStatus(
                    task.getStatus().name()
            );
        }

        if (task.getPriority() != null) {
            response.setPriority(
                    task.getPriority().name()
            );
        }

        if (task.getProject() != null) {

            response.setProjectId(
                    task.getProject().getId()
            );

            response.setProjectName(
                    task.getProject().getName()
            );
        }

        if (task.getSprint() != null) {

            response.setSprintId(
                    task.getSprint().getId()
            );

            response.setSprintName(
                    task.getSprint().getName()
            );
        }

        if (task.getAssignedTo() != null) {

            response.setAssignedToUserId(
                    task.getAssignedTo().getId()
            );

            response.setAssignedToName(
                    task.getAssignedTo().getName()
            );
        }

        response.setDueDate(
                task.getDueDate()
        );

        return response;
    }

    private SearchResponse toSprintResponse(
            Sprint sprint
    ) {

        SearchResponse response =
                new SearchResponse();

        response.setType("SPRINT");
        response.setId(sprint.getId());
        response.setTitle(sprint.getName());
        response.setDescription(sprint.getGoal());

        if (sprint.getStatus() != null) {
            response.setStatus(
                    sprint.getStatus().name()
            );
        }

        if (sprint.getProject() != null) {

            response.setProjectId(
                    sprint.getProject().getId()
            );

            response.setProjectName(
                    sprint.getProject().getName()
            );
        }

        response.setStartDate(
                sprint.getStartDate()
        );

        response.setEndDate(
                sprint.getEndDate()
        );

        return response;
    }

    private SearchResponse toUserResponse(
            User user
    ) {

        SearchResponse response =
                new SearchResponse();

        response.setType("USER");
        response.setId(user.getId());
        response.setTitle(user.getName());
        response.setEmail(user.getEmail());

        if (user.getRole() != null) {
            response.setRole(
                    user.getRole().name()
            );
        }

        return response;
    }
}