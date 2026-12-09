import { useState } from "react";
import { apiRequest } from "../api/api";

function EditTask({ task }) {
    const [title, setTitle] = useState(task.title);
    const [description, setDescription] = useState(task.description || "");
    const [priority, setPriority] = useState(task.priority);
    const [assignedToUserId, setAssignedToUserId] = useState(
        task.assignedToId || ""
    );
    const [dueDate, setDueDate] = useState(task.dueDate || "");
    const [sprintId, setSprintId] = useState(task.sprintId || "");
    const handleSubmit = async (event) => {
        event.preventDefault();

        try {
            await apiRequest(
                `/api/projects/${task.projectId}/tasks/${task.id}`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        title: title,
                        description: description,
                        priority: priority,
                        assignedToUserId: Number(assignedToUserId),
                        sprintId: sprintId ? Number(sprintId) : null,
                        dueDate: dueDate || null
                    })
                }
            );

            window.location.reload();
        } catch (error) {
            console.error("Update task error:", error);
        }
    };

    return (
        <div>
            <h3>Edit Task</h3>

            <form onSubmit={handleSubmit}>
                <div>
                    <label>Title</label>
                    <br />
                    <input
                        type="text"
                        value={title}
                        onChange={(event) => setTitle(event.target.value)}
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
                        <option value="LOW">LOW</option>
                        <option value="MEDIUM">MEDIUM</option>
                        <option value="HIGH">HIGH</option>
                        <option value="CRITICAL">CRITICAL</option>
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

                <button type="submit">
                    Update Task
                </button>
            </form>
        </div>
    );
}

export default EditTask;