import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import TaskDetails from "./TaskDetails";
import CreateTask from "./CreateTask";
import EditTask from "./EditTask";

function Tasks({ projectId }) {
    const [tasks, setTasks] = useState([]);
    const [selectedTaskId, setSelectedTaskId] = useState(null);
    const [editingTaskId, setEditingTaskId] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadTasks = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/tasks`
                );

                setTasks(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadTasks();
    }, [projectId]);

    const handleStatusChange = async (taskId, status) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/tasks/${taskId}/status`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        status: status
                    })
                }
            );

            window.location.reload();
        } catch (error) {
            setError(error.message);
        }
    };

    const handleDeleteTask = async (taskId) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/tasks/${taskId}`,
                {
                    method: "DELETE"
                }
            );

            window.location.reload();
        } catch (error) {
            setError(error.message);
        }
    };

    if (error) {
        return <p>{error}</p>;
    }

    return (
        <div>
            <h2>Tasks</h2>

            <CreateTask
                projectId={projectId}
                onTaskCreated={() => window.location.reload()}
            />

            {tasks.length === 0 ? (
                <p>No tasks found.</p>
            ) : (
                tasks.map((task) => (
                    <div key={task.id}>
                        <h3>{task.title}</h3>

                        <p>
                            {task.description}
                        </p>

                        <select
                            value={task.status}
                            onChange={(event) =>
                                handleStatusChange(
                                    task.id,
                                    event.target.value
                                )
                            }
                        >
                            <option value="TODO">TODO</option>
                            <option value="IN_PROGRESS">IN_PROGRESS</option>
                            <option value="CODE_REVIEW">CODE_REVIEW</option>
                            <option value="TESTING">TESTING</option>
                            <option value="DONE">DONE</option>
                        </select>

                        <p>
                            Priority: {task.priority}
                        </p>

                        <p>
                            Assigned To: {task.assignedToName}
                        </p>

                        <p>
                            Sprint: {task.sprintName || "No Sprint"}
                        </p>

                        <p>
                            Due Date: {task.dueDate || "No due date"}
                        </p>

                        <button
                            onClick={() => setSelectedTaskId(task.id)}
                        >
                            View Details
                        </button>

                        <button
                            onClick={() => setEditingTaskId(task.id)}
                        >
                            Edit Task
                        </button>

                        <button
                            onClick={() => handleDeleteTask(task.id)}
                        >
                            Delete Task
                        </button>
                        <hr />
                    </div>
                ))
            )}

            {selectedTaskId && (
                <TaskDetails
                    projectId={projectId}
                    taskId={selectedTaskId}
                />
            )}

            {editingTaskId && (
                <EditTask
                    task={tasks.find(
                        (task) => task.id === editingTaskId
                    )}
                />
            )}
        </div>
    );
}

export default Tasks;