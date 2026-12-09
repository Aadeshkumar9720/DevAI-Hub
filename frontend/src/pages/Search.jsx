import { useState } from "react";
import { apiRequest } from "../api/api";

function Search() {
    const [type, setType] = useState("PROJECT");
    const [keyword, setKeyword] = useState("");

    const [status, setStatus] = useState("");
    const [priority, setPriority] = useState("");

    const [projectId, setProjectId] = useState("");
    const [sprintId, setSprintId] = useState("");
    const [assignedToUserId, setAssignedToUserId] = useState("");

    const [dueDateFrom, setDueDateFrom] = useState("");
    const [dueDateTo, setDueDateTo] = useState("");

    const [startDateFrom, setStartDateFrom] = useState("");
    const [startDateTo, setStartDateTo] = useState("");

    const [endDateFrom, setEndDateFrom] = useState("");
    const [endDateTo, setEndDateTo] = useState("");

    const [role, setRole] = useState("");

    const [results, setResults] = useState([]);
    const [loading, setLoading] = useState(false);
    const [searched, setSearched] = useState(false);
    const [error, setError] = useState("");

    const resetFilters = () => {
        setKeyword("");
        setStatus("");
        setPriority("");
        setProjectId("");
        setSprintId("");
        setAssignedToUserId("");
        setDueDateFrom("");
        setDueDateTo("");
        setStartDateFrom("");
        setStartDateTo("");
        setEndDateFrom("");
        setEndDateTo("");
        setRole("");
        setResults([]);
        setSearched(false);
        setError("");
    };

    const handleTypeChange = (event) => {
        setType(event.target.value);
        resetFilters();
    };

    const search = async () => {
        try {
            setLoading(true);
            setError("");

            const params = new URLSearchParams();

            params.append("type", type);

            if (keyword.trim()) {
                params.append(
                    "keyword",
                    keyword.trim()
                );
            }

            if (status) {
                params.append("status", status);
            }

            if (priority) {
                params.append("priority", priority);
            }

            if (projectId.trim()) {
                params.append(
                    "projectId",
                    projectId.trim()
                );
            }

            if (sprintId.trim()) {
                params.append(
                    "sprintId",
                    sprintId.trim()
                );
            }

            if (assignedToUserId.trim()) {
                params.append(
                    "assignedToUserId",
                    assignedToUserId.trim()
                );
            }

            if (dueDateFrom) {
                params.append(
                    "dueDateFrom",
                    dueDateFrom
                );
            }

            if (dueDateTo) {
                params.append(
                    "dueDateTo",
                    dueDateTo
                );
            }

            if (startDateFrom) {
                params.append(
                    "startDateFrom",
                    startDateFrom
                );
            }

            if (startDateTo) {
                params.append(
                    "startDateTo",
                    startDateTo
                );
            }

            if (endDateFrom) {
                params.append(
                    "endDateFrom",
                    endDateFrom
                );
            }

            if (endDateTo) {
                params.append(
                    "endDateTo",
                    endDateTo
                );
            }

            if (role) {
                params.append("role", role);
            }

            const data = await apiRequest(
                `/api/search?${params.toString()}`
            );

            setResults(data);
            setSearched(true);

        } catch (error) {
            setError(error.message);
            setResults([]);
            setSearched(true);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div>
            <div
                style={{
                    marginBottom: "24px"
                }}
            >
                <h1
                    style={{
                        marginBottom: "8px"
                    }}
                >
                    Advanced Search
                </h1>

                <p
                    style={{
                        margin: 0,
                        color: "#666"
                    }}
                >
                    Search projects, tasks, sprints and users
                    using multiple filters.
                </p>
            </div>

            <div
                style={{
                    border: "1px solid #ddd",
                    borderRadius: "10px",
                    padding: "20px",
                    backgroundColor: "#fff",
                    marginBottom: "24px"
                }}
            >
                <div
                    style={{
                        display: "grid",
                        gridTemplateColumns:
                            "repeat(auto-fit, minmax(220px, 1fr))",
                        gap: "16px"
                    }}
                >
                    <div>
                        <label>
                            <strong>Search Type</strong>
                        </label>

                        <select
                            value={type}
                            onChange={handleTypeChange}
                            style={{
                                width: "100%",
                                marginTop: "6px",
                                padding: "9px"
                            }}
                        >
                            <option value="PROJECT">
                                Projects
                            </option>

                            <option value="TASK">
                                Tasks
                            </option>

                            <option value="SPRINT">
                                Sprints
                            </option>

                            <option value="USER">
                                Users
                            </option>
                        </select>
                    </div>

                    <div>
                        <label>
                            <strong>Keyword</strong>
                        </label>

                        <input
                            type="text"
                            value={keyword}
                            onChange={(e) =>
                                setKeyword(e.target.value)
                            }
                            placeholder="Search..."
                            style={{
                                width: "100%",
                                marginTop: "6px",
                                padding: "9px",
                                boxSizing: "border-box"
                            }}
                            onKeyDown={(e) => {
                                if (e.key === "Enter") {
                                    search();
                                }
                            }}
                        />
                    </div>
                </div>

                {type === "PROJECT" && (
                    <div
                        style={{
                            marginTop: "18px"
                        }}
                    >
                        <label>
                            <strong>Project Status</strong>
                        </label>

                        <select
                            value={status}
                            onChange={(e) =>
                                setStatus(e.target.value)
                            }
                            style={{
                                width: "100%",
                                maxWidth: "300px",
                                display: "block",
                                marginTop: "6px",
                                padding: "9px"
                            }}
                        >
                            <option value="">
                                All Statuses
                            </option>

                            <option value="PLANNING">
                                Planning
                            </option>

                            <option value="ACTIVE">
                                Active
                            </option>

                            <option value="ON_HOLD">
                                On Hold
                            </option>

                            <option value="COMPLETED">
                                Completed
                            </option>

                            <option value="ARCHIVED">
                                Archived
                            </option>
                        </select>
                    </div>
                )}

                {type === "TASK" && (
                    <div
                        style={{
                            marginTop: "18px"
                        }}
                    >
                        <div
                            style={{
                                display: "grid",
                                gridTemplateColumns:
                                    "repeat(auto-fit, minmax(220px, 1fr))",
                                gap: "16px"
                            }}
                        >
                            <div>
                                <label>
                                    <strong>Status</strong>
                                </label>

                                <select
                                    value={status}
                                    onChange={(e) =>
                                        setStatus(e.target.value)
                                    }
                                    style={{
                                        width: "100%",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                >
                                    <option value="">
                                        All Statuses
                                    </option>

                                    <option value="TODO">
                                        To Do
                                    </option>

                                    <option value="IN_PROGRESS">
                                        In Progress
                                    </option>

                                    <option value="CODE_REVIEW">
                                        Code Review
                                    </option>

                                    <option value="TESTING">
                                        Testing
                                    </option>

                                    <option value="DONE">
                                        Done
                                    </option>
                                </select>
                            </div>

                            <div>
                                <label>
                                    <strong>Priority</strong>
                                </label>

                                <select
                                    value={priority}
                                    onChange={(e) =>
                                        setPriority(e.target.value)
                                    }
                                    style={{
                                        width: "100%",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                >
                                    <option value="">
                                        All Priorities
                                    </option>

                                    <option value="LOW">
                                        Low
                                    </option>

                                    <option value="MEDIUM">
                                        Medium
                                    </option>

                                    <option value="HIGH">
                                        High
                                    </option>

                                    <option value="CRITICAL">
                                        Critical
                                    </option>
                                </select>
                            </div>

                            <div>
                                <label>
                                    <strong>Project ID</strong>
                                </label>

                                <input
                                    type="number"
                                    value={projectId}
                                    onChange={(e) =>
                                        setProjectId(e.target.value)
                                    }
                                    placeholder="Optional"
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Sprint ID</strong>
                                </label>

                                <input
                                    type="number"
                                    value={sprintId}
                                    onChange={(e) =>
                                        setSprintId(e.target.value)
                                    }
                                    placeholder="Optional"
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Assigned User ID</strong>
                                </label>

                                <input
                                    type="number"
                                    value={assignedToUserId}
                                    onChange={(e) =>
                                        setAssignedToUserId(
                                            e.target.value
                                        )
                                    }
                                    placeholder="Optional"
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Due Date From</strong>
                                </label>

                                <input
                                    type="date"
                                    value={dueDateFrom}
                                    onChange={(e) =>
                                        setDueDateFrom(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Due Date To</strong>
                                </label>

                                <input
                                    type="date"
                                    value={dueDateTo}
                                    onChange={(e) =>
                                        setDueDateTo(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>
                        </div>
                    </div>
                )}

                {type === "SPRINT" && (
                    <div
                        style={{
                            marginTop: "18px"
                        }}
                    >
                        <div
                            style={{
                                display: "grid",
                                gridTemplateColumns:
                                    "repeat(auto-fit, minmax(220px, 1fr))",
                                gap: "16px"
                            }}
                        >
                            <div>
                                <label>
                                    <strong>Status</strong>
                                </label>

                                <select
                                    value={status}
                                    onChange={(e) =>
                                        setStatus(e.target.value)
                                    }
                                    style={{
                                        width: "100%",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                >
                                    <option value="">
                                        All Statuses
                                    </option>

                                    <option value="PLANNED">
                                        Planned
                                    </option>

                                    <option value="ACTIVE">
                                        Active
                                    </option>

                                    <option value="COMPLETED">
                                        Completed
                                    </option>

                                    <option value="CANCELLED">
                                        Cancelled
                                    </option>
                                </select>
                            </div>

                            <div>
                                <label>
                                    <strong>Project ID</strong>
                                </label>

                                <input
                                    type="number"
                                    value={projectId}
                                    onChange={(e) =>
                                        setProjectId(e.target.value)
                                    }
                                    placeholder="Optional"
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "9px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Start Date From</strong>
                                </label>

                                <input
                                    type="date"
                                    value={startDateFrom}
                                    onChange={(e) =>
                                        setStartDateFrom(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>Start Date To</strong>
                                </label>

                                <input
                                    type="date"
                                    value={startDateTo}
                                    onChange={(e) =>
                                        setStartDateTo(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>End Date From</strong>
                                </label>

                                <input
                                    type="date"
                                    value={endDateFrom}
                                    onChange={(e) =>
                                        setEndDateFrom(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>

                            <div>
                                <label>
                                    <strong>End Date To</strong>
                                </label>

                                <input
                                    type="date"
                                    value={endDateTo}
                                    onChange={(e) =>
                                        setEndDateTo(
                                            e.target.value
                                        )
                                    }
                                    style={{
                                        width: "100%",
                                        boxSizing: "border-box",
                                        marginTop: "6px",
                                        padding: "8px"
                                    }}
                                />
                            </div>
                        </div>
                    </div>
                )}

                {type === "USER" && (
                    <div
                        style={{
                            marginTop: "18px"
                        }}
                    >
                        <label>
                            <strong>User Role</strong>
                        </label>

                        <select
                            value={role}
                            onChange={(e) =>
                                setRole(e.target.value)
                            }
                            style={{
                                width: "100%",
                                maxWidth: "300px",
                                display: "block",
                                marginTop: "6px",
                                padding: "9px"
                            }}
                        >
                            <option value="">
                                All Roles
                            </option>

                            <option value="ADMIN">
                                Admin
                            </option>

                            <option value="PROJECT_MANAGER">
                                Project Manager
                            </option>

                            <option value="DEVELOPER">
                                Developer
                            </option>

                            <option value="TESTER">
                                Tester
                            </option>

                            <option value="CLIENT">
                                Client
                            </option>
                        </select>

                        <div
                            style={{
                                marginTop: "16px"
                            }}
                        >
                            <label>
                                <strong>Project ID</strong>
                            </label>

                            <input
                                type="number"
                                value={projectId}
                                onChange={(e) =>
                                    setProjectId(e.target.value)
                                }
                                placeholder="Optional"
                                style={{
                                    width: "100%",
                                    maxWidth: "300px",
                                    boxSizing: "border-box",
                                    marginTop: "6px",
                                    padding: "9px"
                                }}
                            />
                        </div>
                    </div>
                )}

                <div
                    style={{
                        marginTop: "22px"
                    }}
                >
                    <button
                        onClick={search}
                        disabled={loading}
                        style={{
                            padding: "10px 18px",
                            marginRight: "10px",
                            cursor: loading
                                ? "not-allowed"
                                : "pointer"
                        }}
                    >
                        {loading
                            ? "Searching..."
                            : "Search"}
                    </button>

                    <button
                        onClick={resetFilters}
                        disabled={loading}
                        style={{
                            padding: "10px 18px",
                            cursor: loading
                                ? "not-allowed"
                                : "pointer"
                        }}
                    >
                        Clear
                    </button>
                </div>

                {error && (
                    <p
                        style={{
                            marginTop: "16px",
                            color: "#b00020"
                        }}
                    >
                        {error}
                    </p>
                )}
            </div>

            {searched && (
                <div
                    style={{
                        border: "1px solid #ddd",
                        borderRadius: "10px",
                        padding: "20px",
                        backgroundColor: "#fff"
                    }}
                >
                    <h2
                        style={{
                            marginTop: 0,
                            marginBottom: "18px"
                        }}
                    >
                        Search Results ({results.length})
                    </h2>

                    {results.length === 0 && (
                        <p>
                            No matching results found.
                        </p>
                    )}

                    {results.map((result) => (
                        <div
                            key={`${result.type}-${result.id}`}
                            style={{
                                padding: "16px",
                                marginBottom: "12px",
                                border: "1px solid #ddd",
                                borderRadius: "8px"
                            }}
                        >
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent:
                                        "space-between",
                                    gap: "12px",
                                    flexWrap: "wrap"
                                }}
                            >
                                <h3
                                    style={{
                                        margin: 0
                                    }}
                                >
                                    {result.title}
                                </h3>

                                <span>
                                    {result.type}
                                </span>
                            </div>

                            {result.description && (
                                <p>
                                    {result.description}
                                </p>
                            )}

                            {result.type === "PROJECT" && (
                                <>
                                    <p>
                                        <strong>
                                            Status:
                                        </strong>{" "}
                                        {result.status}
                                    </p>

                                    {result.ownerName && (
                                        <p>
                                            <strong>
                                                Owner:
                                            </strong>{" "}
                                            {result.ownerName}
                                        </p>
                                    )}
                                </>
                            )}

                            {result.type === "TASK" && (
                                <>
                                    <p>
                                        <strong>
                                            Status:
                                        </strong>{" "}
                                        {result.status}
                                    </p>

                                    <p>
                                        <strong>
                                            Priority:
                                        </strong>{" "}
                                        {result.priority}
                                    </p>

                                    {result.projectName && (
                                        <p>
                                            <strong>
                                                Project:
                                            </strong>{" "}
                                            {result.projectName}
                                        </p>
                                    )}

                                    {result.sprintName && (
                                        <p>
                                            <strong>
                                                Sprint:
                                            </strong>{" "}
                                            {result.sprintName}
                                        </p>
                                    )}

                                    {result.assignedToName && (
                                        <p>
                                            <strong>
                                                Assigned To:
                                            </strong>{" "}
                                            {result.assignedToName}
                                        </p>
                                    )}

                                    {result.dueDate && (
                                        <p>
                                            <strong>
                                                Due Date:
                                            </strong>{" "}
                                            {result.dueDate}
                                        </p>
                                    )}
                                </>
                            )}

                            {result.type === "SPRINT" && (
                                <>
                                    <p>
                                        <strong>
                                            Status:
                                        </strong>{" "}
                                        {result.status}
                                    </p>

                                    {result.projectName && (
                                        <p>
                                            <strong>
                                                Project:
                                            </strong>{" "}
                                            {result.projectName}
                                        </p>
                                    )}

                                    {result.startDate && (
                                        <p>
                                            <strong>
                                                Start:
                                            </strong>{" "}
                                            {result.startDate}
                                        </p>
                                    )}

                                    {result.endDate && (
                                        <p>
                                            <strong>
                                                End:
                                            </strong>{" "}
                                            {result.endDate}
                                        </p>
                                    )}
                                </>
                            )}

                            {result.type === "USER" && (
                                <>
                                    {result.email && (
                                        <p>
                                            <strong>
                                                Email:
                                            </strong>{" "}
                                            {result.email}
                                        </p>
                                    )}

                                    {result.role && (
                                        <p>
                                            <strong>
                                                Role:
                                            </strong>{" "}
                                            {result.role}
                                        </p>
                                    )}
                                </>
                            )}
                        </div>
                    ))}
                </div>
            )}
        </div>
    );
}

export default Search;