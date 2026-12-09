import { useState } from "react";
import { apiRequest } from "../api/api";

function CreateSprint({ projectId }) {
    const [name, setName] = useState("");
    const [goal, setGoal] = useState("");
    const [startDate, setStartDate] = useState("");
    const [endDate, setEndDate] = useState("");
    const handleSubmit = async (event) => {
        event.preventDefault();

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

            window.location.reload();
        } catch (error) {
            console.error("Create sprint error:", error);
        }
    };
    return (
        <div>
            <h3>Create Sprint</h3>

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

                <button type="submit">
                    Create Sprint
                </button>
            </form>
        </div>
    );
}

export default CreateSprint;