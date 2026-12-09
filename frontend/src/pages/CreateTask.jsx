import { useState } from "react";
import { apiRequest } from "../api/api";

function CreateTask({ projectId, onTaskCreated }) {
    const [title, setTitle] = useState("");
    const [description, setDescription] = useState("");
    const [priority, setPriority] = useState("");
    const [assignedToUserId, setAssignedToUserId] = useState("");
    const [dueDate, setDueDate] = useState("");
    const [sprintId, setSprintId] = useState("");
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    const handleSubmit = async (event) => {
        event.preventDefault();

        try {
            setError("");
            setMessage("");

            const data = {
                title,
                description,
                priority,
                assignedToUserId: Number(assignedToUserId),
                dueDate: dueDate || null,
                sprintId: sprintId ? Number(sprintId) : null
            };

            await apiRequest(
                `/api/projects/${projectId}/tasks`,
                {
                    method: "POST",
                    body: JSON.stringify(data)
                }
            );

            setMessage("Task created successfully.");
            onTaskCreated();

            setTitle("");
            setDescription("");
            setPriority("");
            setAssignedToUserId("");
            setDueDate("");
            setSprintId("");
        } catch (error) {
            setError(error.message);
        }
    };
    return (

        <div>
            <h2>Create Task</h2>
            {message && <p>{message}</p>}

            {error && <p>{error}</p>}

            <form onSubmit={handleSubmit}>
                <div>
                    <label>Title</label>
                    <br />
                    <input
                        type="text"
                        value={title}
                        onChange={(event) =>
                            setTitle(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Description</label>
                    <br />
                    <textarea
                        value={description}
                        onChange={(event) =>
                            setDescription(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Priority</label>
                    <br />

                    <select
                        value={priority}
                        onChange={(event) =>
                            setPriority(event.target.value)
                        }
                    >
                        <option value="">Select Priority</option>
                        <option value="LOW">Low</option>
                        <option value="MEDIUM">Medium</option>
                        <option value="HIGH">High</option>
                        <option value="CRITICAL">Critical</option>
                    </select>
                </div>

                <br />

                <div>
                    <label>Assigned User ID</label>
                    <br />
                    <input
                        type="number"
                        value={assignedToUserId}
                        onChange={(event) =>
                            setAssignedToUserId(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Due Date</label>
                    <br />
                    <input
                        type="date"
                        value={dueDate}
                        onChange={(event) =>
                            setDueDate(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Sprint ID</label>
                    <br />
                    <input
                        type="number"
                        value={sprintId}
                        onChange={(event) =>
                            setSprintId(event.target.value)
                        }
                    />
                </div>

                <br />

                <button type="submit">
                    Create Task
                </button>
            </form>
        </div>
    );
}

export default CreateTask;