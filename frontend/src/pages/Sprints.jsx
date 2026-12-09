import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import CreateSprint from "./CreateSprint";
import SprintKanban from "./SprintKanban";

function Sprints({ projectId }) {
    const [sprints, setSprints] = useState([]);
    const [error, setError] = useState("");
    const [selectedSprintId, setSelectedSprintId] = useState(null);

    useEffect(() => {
        const loadSprints = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/sprints`
                );

                setSprints(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadSprints();
    }, [projectId]);

    const handleStatusChange = async (sprintId, status) => {
        try {
            await apiRequest(
                `/api/projects/${projectId}/sprints/${sprintId}/status`,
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

    if (error) {
        return <p>{error}</p>;
    }

    return (
        <div>
            <h2>Sprints</h2>

            <CreateSprint projectId={projectId} />

            {sprints.length === 0 ? (
                <p>No sprints found.</p>
            ) : (
                sprints.map((sprint) => (
                    <div key={sprint.id}>
                        <h3>{sprint.name}</h3>

                        <p>
                            Goal: {sprint.goal || "No goal"}
                        </p>

                        <select
                            value={sprint.status}
                            onChange={(event) =>
                                handleStatusChange(
                                    sprint.id,
                                    event.target.value
                                )
                            }
                        >
                            <option value="PLANNED">PLANNED</option>
                            <option value="ACTIVE">ACTIVE</option>
                            <option value="COMPLETED">COMPLETED</option>
                            <option value="CANCELLED">CANCELLED</option>
                        </select>

                        <p>
                            Start Date: {sprint.startDate}
                        </p>

                        <p>
                            End Date: {sprint.endDate}
                        </p>

                        <button
                            onClick={() =>
                                setSelectedSprintId(sprint.id)
                            }
                        >
                            View Kanban
                        </button>

                        <hr />
                    </div>
                ))
            )}

            {selectedSprintId && (
                <div>
                    <button
                        onClick={() => setSelectedSprintId(null)}
                    >
                        Back to Sprints
                    </button>

                    <SprintKanban
                        projectId={projectId}
                        sprintId={selectedSprintId}
                    />
                </div>
            )}
        </div>
    );
}

export default Sprints;