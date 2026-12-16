import { useState } from "react";
import { apiRequest } from "../api/api";

function CreateSprint({ projectId, onSprintCreated }) {
    const [error, setError] = useState("");
    const [submitting, setSubmitting] = useState(false);
    const [name, setName] = useState("");
    const [goal, setGoal] = useState("");
    const [startDate, setStartDate] = useState("");
    const [endDate, setEndDate] = useState("");
    const handleSubmit = async (event) => {

        event.preventDefault();

        if (submitting) {
            return;
        }

        setError("");
        setSubmitting(true);

        try {

            await apiRequest(
                `/api/projects/${projectId}/sprints`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        name: name,
                        goal: goal,
                        startDate: startDate,
                        endDate: endDate
                    })
                }
            );

            if (onSprintCreated) {
                onSprintCreated();
            } else {
                window.location.reload();
            }

        } catch (error) {

            setError(error.message);

        } finally {

            setSubmitting(false);
        }
    };
    return (
        <div>
            <h3>Create Sprint</h3>
            {error && (
                <p style={{ color: "red" }}>
                    {error}
                </p>
            )}

            <form onSubmit={handleSubmit}>
                <div>
                    <label>Sprint Name</label>
                    <br />
                    <input
                        type="text"
                        value={name}
                        onChange={(event) =>
                            setName(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Goal</label>
                    <br />
                    <textarea
                        value={goal}
                        onChange={(event) =>
                            setGoal(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Start Date</label>
                    <br />
                    <input
                        type="date"
                        value={startDate}
                        onChange={(event) =>
                            setStartDate(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>End Date</label>
                    <br />
                    <input
                        type="date"
                        value={endDate}
                        onChange={(event) =>
                            setEndDate(event.target.value)
                        }
                    />
                </div>

                <br />

                <button
                    type="submit"
                    disabled={submitting}
                >
                    {submitting
                        ? "Creating..."
                        : "Create Sprint"}
                </button>
            </form>
        </div>
    );
}

export default CreateSprint;