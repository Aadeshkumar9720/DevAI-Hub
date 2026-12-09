import { useState } from "react";
import { apiRequest } from "../api/api";

function AddMember({ projectId }) {
    const [email, setEmail] = useState("");
    const [role, setRole] = useState("");
    const handleSubmit = async (event) => {
        event.preventDefault();

        try {
            await apiRequest(
                `/api/projects/${projectId}/members`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        email: email,
                        role: role
                    })
                }
            );

            window.location.reload();
        } catch (error) {
            console.error("Add member error:", error);
            alert(error.message);
        }
    };
    return (
        <div>
            <h3>Add Project Member</h3>

            <form onSubmit={handleSubmit}>
                <div>
                    <label>Member Email</label>
                    <br />
                    <input
                        type="email"
                        placeholder="Enter member email"
                        value={email}
                        onChange={(event) =>
                            setEmail(event.target.value)
                        }
                    />
                </div>

                <br />

                <div>
                    <label>Role</label>
                    <br />
                    <select
                        value={role}
                        onChange={(event) =>
                            setRole(event.target.value)
                        }
                    >
                        <option value="">
                            Select Role
                        </option>
                        <option value="PROJECT_MANAGER">
                            PROJECT_MANAGER
                        </option>
                        <option value="DEVELOPER">
                            DEVELOPER
                        </option>
                        <option value="TESTER">
                            TESTER
                        </option>
                        <option value="CLIENT">
                            CLIENT
                        </option>
                    </select>
                </div>

                <br />

                <button type="submit">
                    Add Member
                </button>
            </form>
        </div>
    );
}

export default AddMember;