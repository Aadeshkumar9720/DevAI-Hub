
import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function Projects({ onProjectSelect }) {
    const [projects, setProjects] = useState([]);
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(true);

    const [showForm, setShowForm] = useState(false);
    const [projectName, setProjectName] = useState("");
    const [description, setDescription] = useState("");
    const [creating, setCreating] = useState(false);
    const [success, setSuccess] = useState("");

    const loadProjects = async () => {
        try {
            setError("");

            const data = await apiRequest("/api/projects");
            setProjects(Array.isArray(data) ? data : []);
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        loadProjects();
    }, []);

    const handleCreateProject = async (e) => {
        e.preventDefault();

        if (!projectName.trim()) {
            setError("Project name is required.");
            return;
        }

        try {
            setCreating(true);
            setError("");
            setSuccess("");

            await apiRequest("/api/projects", {
                method: "POST",
                body: JSON.stringify({
                    name: projectName.trim(),
                    description: description.trim()
                })
            });

            setProjectName("");
            setDescription("");
            setShowForm(false);

            await loadProjects();

            setSuccess("Project created successfully!");
        } catch (err) {
            setError(err.message);
        } finally {
            setCreating(false);
        }
    };

    return (
        <div style={{ padding: "10px" }}>

            {/* PAGE HEADER */}
            <div style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                flexWrap: "wrap",
                gap: "12px",
                marginBottom: "24px"
            }}>
                <div>
                    <h1 style={{ marginBottom: "6px" }}>
                        My Projects
                    </h1>

                    <p style={{ color: "#777" }}>
                        Manage and organize your development projects.
                    </p>
                </div>

                <button
                    onClick={() => {
                        setShowForm(!showForm);
                        setError("");
                        setSuccess("");
                    }}
                    style={{
                        padding: "11px 18px",
                        backgroundColor: "#2563eb",
                        color: "white",
                        border: "none",
                        borderRadius: "7px",
                        cursor: "pointer",
                        fontWeight: "600"
                    }}
                >
                    {showForm ? "Cancel" : "+ Create New Project"}
                </button>
            </div>

            {/* CREATE PROJECT FORM */}
            {showForm && (
                <form
                    onSubmit={handleCreateProject}
                    style={{
                        padding: "22px",
                        marginBottom: "24px",
                        border: "1px solid #ddd",
                        borderRadius: "10px",
                        backgroundColor: "#fff"
                    }}
                >
                    <h2 style={{ marginBottom: "20px" }}>
                        Create New Project
                    </h2>

                    <div style={{ marginBottom: "18px" }}>
                        <label style={{
                            display: "block",
                            marginBottom: "8px",
                            fontWeight: "600"
                        }}>
                            Project Name *
                        </label>

                        <input
                            type="text"
                            value={projectName}
                            onChange={(e) =>
                                setProjectName(e.target.value)
                            }
                            placeholder="Enter project name"
                            maxLength={150}
                            required
                            style={{
                                width: "100%",
                                padding: "12px",
                                border: "1px solid #ccc",
                                borderRadius: "6px",
                                boxSizing: "border-box"
                            }}
                        />

                        <small style={{ color: "#777" }}>
                            {projectName.length}/150 characters
                        </small>
                    </div>

                    <div style={{ marginBottom: "20px" }}>
                        <label style={{
                            display: "block",
                            marginBottom: "8px",
                            fontWeight: "600"
                        }}>
                            Description
                        </label>

                        <textarea
                            value={description}
                            onChange={(e) =>
                                setDescription(e.target.value)
                            }
                            placeholder="Describe your project..."
                            maxLength={2000}
                            rows={5}
                            style={{
                                width: "100%",
                                padding: "12px",
                                border: "1px solid #ccc",
                                borderRadius: "6px",
                                resize: "vertical",
                                boxSizing: "border-box"
                            }}
                        />

                        <small style={{ color: "#777" }}>
                            {description.length}/2000 characters
                        </small>
                    </div>

                    <button
                        type="submit"
                        disabled={creating}
                        style={{
                            padding: "11px 20px",
                            backgroundColor: creating
                                ? "#888"
                                : "#16a34a",
                            color: "white",
                            border: "none",
                            borderRadius: "6px",
                            cursor: creating
                                ? "not-allowed"
                                : "pointer",
                            fontWeight: "600"
                        }}
                    >
                        {creating ? "Creating..." : "Create Project"}
                    </button>
                </form>
            )}

            {/* SUCCESS MESSAGE */}
            {success && (
                <p style={{ color: "green", marginBottom: "16px" }}>
                    {success}
                </p>
            )}

            {/* ERROR MESSAGE */}
            {error && (
                <p style={{ color: "red", marginBottom: "16px" }}>
                    {error}
                </p>
            )}

            {/* LOADING */}
            {loading && <p>Loading projects...</p>}

            {/* EMPTY STATE */}
            {!loading && projects.length === 0 && !error && (
                <div style={{
                    padding: "35px",
                    textAlign: "center",
                    border: "1px dashed #bbb",
                    borderRadius: "10px"
                }}>
                    <h3>No projects found</h3>
                    <p style={{ color: "#777" }}>
                        Create your first project to get started.
                    </p>
                </div>
            )}

            {/* PROJECT LIST */}
            {!loading && projects.map((project) => (
                <div
                    key={project.id}
                    style={{
                        padding: "20px",
                        marginBottom: "16px",
                        border: "1px solid #ddd",
                        borderRadius: "9px",
                        backgroundColor: "#fff"
                    }}
                >
                    <h2 style={{
                        marginBottom: "12px",
                        fontSize: "20px"
                    }}>
                        {project.name}
                    </h2>

                    <p style={{ marginBottom: "8px", fontSize: "13px" }}>
                        Project ID: {project.id}
                    </p>

                    <p style={{ marginBottom: "12px" }}>
                        <strong>Description:</strong>{" "}
                        {project.description || "No description provided"}
                    </p>

                    <p style={{ marginBottom: "12px" }}>
                        <strong>Status:</strong> {project.status}
                    </p>

                    <p style={{ marginBottom: "18px" }}>
                        <strong>Owner:</strong>{" "}
                        {project.ownerName || "N/A"}
                    </p>

                    <button
                        onClick={() => onProjectSelect(project.id)}
                        style={{
                            padding: "9px 16px",
                            backgroundColor: "#2563eb",
                            color: "white",
                            border: "none",
                            borderRadius: "6px",
                            cursor: "pointer"
                        }}
                    >
                        Open Project
                    </button>
                </div>
            ))}
        </div>
    );
}

export default Projects;
