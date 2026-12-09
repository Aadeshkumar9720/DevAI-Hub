import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function TaskDetails({ projectId, taskId }) {
    const [task, setTask] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadTask = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/tasks/${taskId}`
                );

                setTask(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadTask();
    }, [projectId, taskId]);

    if (error) {
        return <p>{error}</p>;
    }

    if (!task) {
        return <p>Loading task...</p>;
    }

    return (
        <div>
            <h2>{task.title}</h2>

            <p>
                Description: {task.description}
            </p>

            <p>
                Status: {task.status}
            </p>

            <p>
                Priority: {task.priority}
            </p>

            <p>
                Assigned To: {task.assignedToName}
            </p>

            <p>
                Created By: {task.createdByName}
            </p>

            <p>
                Sprint: {task.sprintName || "No Sprint"}
            </p>

            <p>
                Due Date: {task.dueDate || "No due date"}
            </p>
        </div>
    );
}

export default TaskDetails;