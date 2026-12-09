import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function ProjectDashboard({ projectId }) {
    const [dashboard, setDashboard] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        setDashboard(null);
        setError("");
        const loadDashboard = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/dashboard`
                );

                setDashboard(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadDashboard();
    }, [projectId]);

    if (error) {
        return <p>{error}</p>;
    }

    if (!dashboard) {
        return <p>Loading project dashboard...</p>;
    }

    return (
        <div>
            <h1>{dashboard.projectName}</h1>

            <p>{dashboard.description}</p>

            <p>
                Status: {dashboard.status}
            </p>

            <hr />

            <h2>Task Statistics</h2>

            <p>Total Tasks: {dashboard.totalTasks}</p>
            <p>To Do: {dashboard.todoTasks}</p>
            <p>In Progress: {dashboard.inProgressTasks}</p>
            <p>Code Review: {dashboard.codeReviewTasks}</p>
            <p>Testing: {dashboard.testingTasks}</p>
            <p>Completed: {dashboard.completedTasks}</p>

            <hr />

            <h2>Sprint Statistics</h2>

            <p>Total Sprints: {dashboard.totalSprints}</p>
            <p>Planned: {dashboard.plannedSprints}</p>
            <p>Active: {dashboard.activeSprints}</p>
            <p>Completed: {dashboard.completedSprints}</p>
        </div>
    );
}

export default ProjectDashboard;