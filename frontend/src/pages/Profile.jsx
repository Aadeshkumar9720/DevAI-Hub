import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function Profile({ onLogout }) {
    const [profile, setProfile] = useState(null);
    const [error, setError] = useState("");
    const [editing, setEditing] = useState(false);
    const [name, setName] = useState("");
    const [email, setEmail] = useState("");

    useEffect(() => {
        const loadProfile = async () => {
            try {
                const data = await apiRequest("/api/users/me");

                setProfile(data);
                setName(data.name);
                setEmail(data.email);
            } catch (error) {
                setError(error.message);
            }
        };

        loadProfile();
    }, []);

    const updateProfile = async () => {
        try {
            const updatedProfile = await apiRequest(
                "/api/users/me",
                {
                    method: "PUT",
                    body: JSON.stringify({
                        name,
                        email
                    })
                }
            );

            setProfile(updatedProfile);
            setEditing(false);
        } catch (error) {
            setError(error.message);
        }
    };

    if (error) {
        return <p>{error}</p>;
    }

    if (!profile) {
        return <p>Loading profile...</p>;
    }

    return (
        <div>
            <h1
                style={{
                    marginBottom: "20px"
                }}
            >
                My Profile
            </h1>

            <button
                onClick={onLogout}
                style={{
                    padding: "8px 14px",
                    marginBottom: "20px",
                    cursor: "pointer"
                }}
            >
                Logout
            </button>

            <p
                style={{
                    marginBottom: "10px"
                }}
            >
                <strong>Name:</strong>{" "}
                {profile.name}
            </p>

            <p
                style={{
                    marginBottom: "10px"
                }}
            >
                <strong>Email:</strong>{" "}
                {profile.email}
            </p>

            <p
                style={{
                    marginBottom: "10px"
                }}
            >
                <strong>Role:</strong>{" "}
                {profile.role}
            </p>

            <p
                style={{
                    marginBottom: "10px"
                }}
            >
                <strong>User ID:</strong>{" "}
                {profile.id}
            </p>

            <p
                style={{
                    marginBottom: "18px"
                }}
            >
                <strong>Created At:</strong>{" "}
                {profile.createdAt}
            </p>

            {editing && (
                <div
                    style={{
                        marginTop: "20px",
                        marginBottom: "20px",
                        padding: "16px",
                        border: "1px solid #ccc",
                        borderRadius: "8px"
                    }}
                >
                    <h2
                        style={{
                            marginBottom: "16px"
                        }}
                    >
                        Edit Profile
                    </h2>

                    <div
                        style={{
                            marginBottom: "12px"
                        }}
                    >
                        <label>
                            Name:
                        </label>

                        <br />

                        <input
                            type="text"
                            value={name}
                            onChange={(e) =>
                                setName(e.target.value)
                            }
                        />
                    </div>

                    <div
                        style={{
                            marginBottom: "16px"
                        }}
                    >
                        <label>
                            Email:
                        </label>

                        <br />

                        <input
                            type="email"
                            value={email}
                            onChange={(e) =>
                                setEmail(e.target.value)
                            }
                        />
                    </div>

                    <button
                        onClick={updateProfile}
                        style={{
                            padding: "8px 14px",
                            marginRight: "8px",
                            cursor: "pointer"
                        }}
                    >
                        Save Changes
                    </button>

                    <button
                        onClick={() =>
                            setEditing(false)
                        }
                        style={{
                            padding: "8px 14px",
                            cursor: "pointer"
                        }}
                    >
                        Cancel
                    </button>
                </div>
            )}

            {!editing && (
                <button
                    onClick={() => setEditing(true)}
                    style={{
                        padding: "8px 14px",
                        cursor: "pointer"
                    }}
                >
                    Edit Profile
                </button>
            )}
        </div>
    );
}

export default Profile;