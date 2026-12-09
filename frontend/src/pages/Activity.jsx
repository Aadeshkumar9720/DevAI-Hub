import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function Activity({ projectId }) {
    const [activities, setActivities] = useState([]);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadActivities = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/activities`
                );

                setActivities(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadActivities();
    }, [projectId]);

    if (error) {
        return <p>{error}</p>;
    }

    return (
        <div>
            <h2>Activity</h2>

            {activities.length === 0 ? (
                <p>No activity found.</p>
            ) : (
                activities.map((activity) => (
                    <div key={activity.id}>
                        <h3>{activity.action}</h3>

                        <p>
                            {activity.description}
                        </p>

                        <p>
                            User: {activity.userEmail}
                        </p>

                        <p>
                            Entity: {activity.entityType} #{activity.entityId}
                        </p>

                        <p>
                            Time: {activity.createdAt}
                        </p>

                        <hr />
                    </div>
                ))
            )}
        </div>
    );
}

export default Activity;