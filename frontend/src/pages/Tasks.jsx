
import {
    useEffect,
    useState,
    useCallback,
    useRef
} from "react";

import {
    useNavigate,
    useLocation
} from "react-router-dom";

import { apiRequest } from "../api/api";

import TaskDetails from "./TaskDetails";
import CreateTask from "./CreateTask";
import EditTask from "./EditTask";

import {
    getTaskPath,
    parseTaskRoute
} from "../routes/nestedRoutes";

function Tasks({ projectId }) {

    const navigate = useNavigate();
    const location = useLocation();

    const route = parseTaskRoute(
        location.pathname,
        projectId
    );

    const { mode, taskId } = route;

    const [tasks, setTasks] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    const mounted = useRef(false);
    const currentPath = useRef(location.pathname);

    useEffect(() => {
        currentPath.current = location.pathname;
    }, [location.pathname]);

    // ======================================
    // LOAD TASKS
    // ======================================

    const loadTasks = useCallback(async (signal) => {

        try {

            setLoading(true);
            setError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/tasks`,
                { signal }
            );

            if (mounted.current && !signal?.aborted) {
                setTasks(data);
            }

        } catch (error) {

            if (
                mounted.current &&
                !signal?.aborted
            ) {
                setError(error.message);
            }

        } finally {

            if (
                mounted.current &&
                !signal?.aborted
            ) {
                setLoading(false);
            }
        }

    }, [projectId]);

    useEffect(() => {

        mounted.current = true;

        const controller = new AbortController();

        loadTasks(controller.signal);

        return () => {
            mounted.current = false;
            controller.abort();
        };

    }, [loadTasks]);

    // ======================================
    // NAVIGATION
    // ======================================

    const openTaskList = () => {

        navigate(
            getTaskPath(projectId)
        );
    };

    const openCreateTask = () => {

        navigate(
            getTaskPath(
                projectId,
                null,
                "create"
            )
        );
    };

    const openTaskDetails = (id) => {

        const path = getTaskPath(
            projectId,
            id,
            "details"
        );

        if (path) {
            navigate(path);
        }
    };

    const openEditTask = (id) => {

        const path = getTaskPath(
            projectId,
            id,
            "edit"
        );

        if (path) {
            navigate(path);
        }
    };

    // ======================================
    // CREATE TASK CALLBACK
    // ======================================

    const handleTaskCreated = () => {

        if (!mounted.current) {
            return;
        }

        loadTasks();

        if (
            currentPath.current ===
            location.pathname
        ) {
            navigate(
                getTaskPath(projectId),
                { replace: true }
            );
        }
    };

    // ======================================
    // UPDATE TASK CALLBACK
    // ======================================

    const handleTaskUpdated = () => {

        if (!mounted.current) {
            return;
        }

        loadTasks();

        if (
            currentPath.current ===
            location.pathname
        ) {
            navigate(
                getTaskPath(
                    projectId,
                    taskId,
                    "details"
                ),
                { replace: true }
            );
        }
    };

    // ======================================
    // UPDATE TASK STATUS
    // ======================================

    const handleStatusChange = async (
        id,
        status
    ) => {

        if (busy) {
            return;
        }

        setBusy(true);
        setError("");

        try {

            await apiRequest(
                `/api/projects/${projectId}/tasks/${id}/status`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        status: status
                    })
                }
            );

            if (mounted.current) {
                await loadTasks();
            }

        } catch (error) {

            if (mounted.current) {
                setError(error.message);
            }

        } finally {

            if (mounted.current) {
                setBusy(false);
            }
        }
    };

    // ======================================
    // DELETE TASK
    // ======================================

    const handleDeleteTask = async (id) => {

        if (busy) {
            return;
        }

        const confirmed = window.confirm(
            "Are you sure you want to delete this task?"
        );

        if (!confirmed) {
            return;
        }

        setBusy(true);
        setError("");

        try {

            await apiRequest(
                `/api/projects/${projectId}/tasks/${id}`,
                {
                    method: "DELETE"
                }
            );

            if (mounted.current) {

                const latestRoute = parseTaskRoute(
                    currentPath.current,
                    projectId
                );

                if (latestRoute.taskId === id) {

                    navigate(
                        getTaskPath(projectId),
                        { replace: true }
                    );
                }

                await loadTasks();
            }

        } catch (error) {

            if (mounted.current) {
                setError(error.message);
            }

        } finally {

            if (mounted.current) {
                setBusy(false);
            }
        }
    };

    // ======================================
    // RESOURCE VALIDATION
    // ======================================

    const selectedTask = tasks.find(
        (task) => Number(task.id) === taskId
    );

    // ======================================
    // INVALID ROUTE
    // ======================================

    if (mode === "invalid") {

        return (
            <div>

                <h2>Invalid task route</h2>

                <p>
                    The requested task URL is invalid.
                </p>

                <button onClick={openTaskList}>
                    Back to Tasks
                </button>

            </div>
        );
    }

    // ======================================
    // LOADING STATE
    // ======================================

    if (loading) {

        return <p>Loading tasks...</p>;
    }

    // ======================================
    // CREATE TASK PAGE
    // ======================================

    if (mode === "create") {

        return (
            <div>

                <button onClick={openTaskList}>
                    Back to Tasks
                </button>

                <CreateTask
                    projectId={projectId}
                    onTaskCreated={handleTaskCreated}
                />

            </div>
        );
    }

    // ======================================
    // RESOURCE ACCESS CHECK
    // ======================================

    if (
        (mode === "details" || mode === "edit") &&
        (error || !selectedTask)
    ) {
        return (
            <div>

                <h2>Task unavailable</h2>

                <p>
                    {error ||
                        "The task does not exist or you do not have access to it."}
                </p>

                <button onClick={openTaskList}>
                    Back to Tasks
                </button>
                <button
                    onClick={() => loadTasks()}
                    style={{ marginLeft: "8px" }}
                >
                    Retry
                </button>

            </div>
        );
    }

    // ======================================
    // TASK DETAILS PAGE
    // ======================================

    if (mode === "details") {

        return (
            <div>

                <div
                    style={{
                        display: "flex",
                        gap: "10px",
                        marginBottom: "20px"
                    }}
                >

                    <button onClick={openTaskList}>
                        Back to Tasks
                    </button>

                    <button
                        onClick={() =>
                            openEditTask(taskId)
                        }
                    >
                        Edit Task
                    </button>

                </div>

                <TaskDetails
                    key={`${projectId}-${taskId}`}
                    projectId={projectId}
                    taskId={taskId}
                />

            </div>
        );
    }

    // ======================================
    // EDIT TASK PAGE
    // ======================================

    if (mode === "edit") {

        return (
            <div>

                <div
                    style={{
                        display: "flex",
                        gap: "10px",
                        marginBottom: "20px"
                    }}
                >

                    <button onClick={openTaskList}>
                        Back to Tasks
                    </button>

                    <button
                        onClick={() =>
                            openTaskDetails(taskId)
                        }
                    >
                        Back to Task Details
                    </button>

                </div>

                <EditTask
                    key={`${projectId}-${taskId}`}
                    task={selectedTask}
                    onTaskUpdated={handleTaskUpdated}
                />

            </div>
        );
    }

    // ======================================
    // TASK LIST PAGE
    // ======================================

    return (
        <div>

            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginBottom: "20px"
                }}
            >

                <h2>Tasks</h2>

                <button onClick={openCreateTask}>
                    + Create Task
                </button>

            </div>

            {error && (
                <p style={{ color: "red" }}>
                    {error}
                </p>
            )}

            {tasks.length === 0 ? (

                <p>No tasks found.</p>

            ) : (

                tasks.map((task) => (

                    <div key={task.id}>

                        <h3>{task.title}</h3>

                        <p>{task.description}</p>

                        <select
                            value={task.status}
                            disabled={busy}
                            onChange={(event) =>
                                handleStatusChange(
                                    task.id,
                                    event.target.value
                                )
                            }
                        >

                            <option value="TODO">
                                TODO
                            </option>

                            <option value="IN_PROGRESS">
                                IN_PROGRESS
                            </option>

                            <option value="CODE_REVIEW">
                                CODE_REVIEW
                            </option>

                            <option value="TESTING">
                                TESTING
                            </option>

                            <option value="DONE">
                                DONE
                            </option>

                        </select>

                        <p>
                            Priority: {task.priority}
                        </p>

                        <p>
                            Assigned To: {task.assignedToName}
                        </p>

                        <p>
                            Sprint: {
                            task.sprintName || "No Sprint"
                        }
                        </p>

                        <p>
                            Due Date: {
                            task.dueDate || "No due date"
                        }
                        </p>

                        <div
                            style={{
                                display: "flex",
                                gap: "8px",
                                flexWrap: "wrap"
                            }}
                        >

                            <button
                                onClick={() =>
                                    openTaskDetails(task.id)
                                }
                            >
                                View Details
                            </button>

                            <button
                                onClick={() =>
                                    openEditTask(task.id)
                                }
                            >
                                Edit Task
                            </button>

                            <button
                                disabled={busy}
                                onClick={() =>
                                    handleDeleteTask(task.id)
                                }
                            >
                                Delete Task
                            </button>

                        </div>

                        <hr />

                    </div>
                ))
            )}

        </div>
    );
}

export default Tasks;
