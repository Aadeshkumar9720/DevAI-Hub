import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import AddMember from "./AddMember";

function Members({ projectId }) {
    const [members, setMembers] = useState([]);
    const [error, setError] = useState("");

    useEffect(() => {
        const loadMembers = async () => {
            try {
                const data = await apiRequest(
                    `/api/projects/${projectId}/members`
                );

                setMembers(data);
            } catch (error) {
                setError(error.message);
            }
        };

        loadMembers();
    }, [projectId]);

    const handleRemoveMember = async (userId) => {
        if (!window.confirm("Are you sure you want to remove this member?")) {
            return;
        }

        try {
            await apiRequest(
                `/api/projects/${projectId}/members/${userId}`,
                {
                    method: "DELETE"
                }
            );

            window.location.reload();
        } catch (error) {
            alert(error.message);
        }
    };

    if (error) {
        return <p>{error}</p>;
    }

    return (
        <div>
            <h2>Project Members</h2>

            <AddMember projectId={projectId} />

            {members.length === 0 ? (
                <p>No members found.</p>
            ) : (
                members.map((member) => (
                    <div key={member.id}>
                        <h3>{member.name}</h3>

                        <p>
                            Email: {member.email}
                        </p>

                        <p>
                            Role: {member.role}
                        </p>

                        <p>
                            Status: {member.active ? "Active" : "Inactive"}
                        </p>

                        <p>
                            Joined At: {member.joinedAt}
                        </p>
                        <button
                            onClick={() => handleRemoveMember(member.userId)}
                        >
                            Remove Member
                        </button>
                        <hr />
                    </div>
                ))
            )}
        </div>
    );
}

export default Members;