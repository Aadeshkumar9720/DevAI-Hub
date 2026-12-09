import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function SprintKanban({ projectId, sprintId }) {
    const [board, setBoard] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadKanban = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/sprints/${sprintId}/kanban`
                );

                setBoard(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadKanban();
    }, [projectId, sprintId]);

    if (error) {
        return <p>{error}</p>;
    }

    if (!board) {
        return <p>Loading sprint Kanban...</p>;
    }

    return (
        <div>
            <h3>Sprint Kanban</h3>

            <div>
                <h4>TODO</h4>
                {board.TODO?.map((task) => (
                    <div key={task.id}>
                        <strong>{task.title}</strong>
                        <p>Priority: {task.priority}</p>
                        <p>Assigned To: {task.assignedToName}</p>
                    </div>
                ))}
            </div>

            <div>
                <h4>IN_PROGRESS</h4>
                {board.IN_PROGRESS?.map((task) => (
                    <div key={task.id}>
                        <strong>{task.title}</strong>
                        <p>Priority: {task.priority}</p>
                        <p>Assigned To: {task.assignedToName}</p>
                    </div>
                ))}
            </div>

            <div>
                <h4>CODE_REVIEW</h4>
                {board.CODE_REVIEW?.map((task) => (
                    <div key={task.id}>
                        <strong>{task.title}</strong>
                        <p>Priority: {task.priority}</p>
                        <p>Assigned To: {task.assignedToName}</p>
                    </div>
                ))}
            </div>

            <div>
                <h4>TESTING</h4>
                {board.TESTING?.map((task) => (
                    <div key={task.id}>
                        <strong>{task.title}</strong>
                        <p>Priority: {task.priority}</p>
                        <p>Assigned To: {task.assignedToName}</p>
                    </div>
                ))}
            </div>

            <div>
                <h4>DONE</h4>
                {board.DONE?.map((task) => (
                    <div key={task.id}>
                        <strong>{task.title}</strong>
                        <p>Priority: {task.priority}</p>
                        <p>Assigned To: {task.assignedToName}</p>
                    </div>
                ))}
            </div>
        </div>
    );
}

export default SprintKanban;