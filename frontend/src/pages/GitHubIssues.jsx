import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";
import {
    useQueryNavigation,
    readEnumParam,
    readIdParam
} from "../routes/queryParams";

function GitHubIssues({ projectId }) {
    const { params, updateParams } =
        useQueryNavigation();

    const requestedIssueNumber = readIdParam(
        params,
        "issue"
    );

    const stateFilter = readEnumParam(
        params,
        "issueState",
        ["open", "closed", "all"],
        "open"
    );

    const invalidIssueNumber =
        params.has("issue") &&
        requestedIssueNumber === null;
    const [issues, setIssues] = useState([]);
    const [selectedIssue, setSelectedIssue] = useState(null);


    const [loading, setLoading] = useState(false);
    const [detailsLoading, setDetailsLoading] = useState(false);
    const [actionLoading, setActionLoading] = useState(false);

    const [error, setError] = useState("");

    // -----------------------------
    // Create issue form
    // -----------------------------
    const [showCreateForm, setShowCreateForm] = useState(false);

    const [createForm, setCreateForm] = useState({
        title: "",
        description: "",
        labels: ""
    });

    // -----------------------------
    // Edit issue form
    // -----------------------------
    const [showEditForm, setShowEditForm] = useState(false);

    const [updateForm, setUpdateForm] = useState({
        title: "",
        description: "",
        state: "open",
        labels: ""
    });

    // -----------------------------
    // Comments
    // -----------------------------
    const [comments, setComments] = useState([]);

    const [commentBody, setCommentBody] = useState("");

    const [editingCommentId, setEditingCommentId] = useState(null);
    const [editingCommentBody, setEditingCommentBody] = useState("");

    // -----------------------------
    // Labels
    // -----------------------------
    const [labels, setLabels] = useState([]);
    const [labelInput, setLabelInput] = useState("");

    // -----------------------------
    // Assignees
    // -----------------------------
    const [assignees, setAssignees] = useState([]);
    const [assigneeInput, setAssigneeInput] = useState("");

    // -----------------------------
    // Milestones
    // -----------------------------
    const [milestones, setMilestones] = useState([]);
    const [milestoneState, setMilestoneState] = useState("open");

    const [showMilestoneForm, setShowMilestoneForm] = useState(false);

    const [milestoneForm, setMilestoneForm] = useState({
        title: "",
        description: "",
        state: "open",
        dueOn: ""
    });

    const [editingMilestoneNumber, setEditingMilestoneNumber] =
        useState(null);

    // -----------------------------
    // Helpers
    // -----------------------------

    function parseListInput(value) {
        return value
            .split(",")
            .map((item) => item.trim())
            .filter(Boolean);
    }

    function getErrorMessage(err, fallback) {
        return err?.message || fallback;
    }

    // =========================================================
    // ISSUES
    // =========================================================

    async function loadIssues() {
        try {
            setLoading(true);
            setError("");

            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues?state=${stateFilter}`
            );

            setIssues(Array.isArray(response) ? response : []);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to load GitHub issues."
                )
            );
        } finally {
            setLoading(false);
        }
    }


    async function loadIssueDetails(
        issueNumber,
        signal
    ) {

        const options = signal
            ? { signal }
            : {};

        try {

            setDetailsLoading(true);
            setError("");

            const base =
                `/api/projects/${projectId}/github/issues/${issueNumber}`;

            const response = await apiRequest(
                base,
                options
            );

            if (signal?.aborted) {
                return;
            }

            if (
                !response ||
                Number(response.number) !==
                Number(issueNumber)
            ) {
                throw new Error(
                    "The requested issue is unavailable."
                );
            }

            setSelectedIssue(response);

            setUpdateForm({
                title: response.title || "",
                description: response.description || "",
                state: response.state || "open",
                labels: Array.isArray(response.labels)
                    ? response.labels
                        .map(label =>
                            typeof label === "string"
                                ? label
                                : label?.name
                        )
                        .filter(Boolean)
                        .join(", ")
                    : ""
            });

            const results = await Promise.allSettled([
                apiRequest(`${base}/comments`, options),
                apiRequest(`${base}/labels`, options),
                apiRequest(`${base}/assignees`, options)
            ]);

            if (signal?.aborted) {
                return;
            }

            const getArray = result =>
                result.status === "fulfilled" &&
                Array.isArray(result.value)
                    ? result.value
                    : [];

            setComments(getArray(results[0]));
            setLabels(getArray(results[1]));
            setAssignees(getArray(results[2]));

            if (
                results.some(
                    result => result.status === "rejected"
                )
            ) {
                setError(
                    "Some issue information could not be loaded."
                );
            }

        } catch (err) {

            if (signal?.aborted) {
                return;
            }

            setSelectedIssue(null);
            setComments([]);
            setLabels([]);
            setAssignees([]);

            setError(
                getErrorMessage(
                    err,
                    "Failed to load GitHub issue details."
                )
            );

        } finally {

            if (!signal?.aborted) {
                setDetailsLoading(false);
            }
        }
    }


    async function createIssue(event) {
        event.preventDefault();

        if (!createForm.title.trim()) {
            setError("Issue title is required.");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const payload = {
                title: createForm.title.trim(),
                description: createForm.description,
                labels: parseListInput(createForm.labels)
            };

            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues`,
                {
                    method: "POST",
                    body: JSON.stringify(payload)
                }
            );

            setCreateForm({
                title: "",
                description: "",
                labels: ""
            });

            setShowCreateForm(false);

            await loadIssues();

            if (response?.number) {

                updateParams({
                    issue: response.number
                });
            }
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to create GitHub issue."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function updateIssue(event) {
        event.preventDefault();

        if (!selectedIssue) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const payload = {
                title: updateForm.title,
                description: updateForm.description,
                state: updateForm.state,
                labels: parseListInput(updateForm.labels)
            };

            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}`,
                {
                    method: "PATCH",
                    body: JSON.stringify(payload)
                }
            );

            setSelectedIssue(response);
            setShowEditForm(false);

            await loadIssues();
            await loadIssueDetails(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to update GitHub issue."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    // =========================================================
    // COMMENTS
    // =========================================================

    async function loadComments(issueNumber) {
        try {
            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues/${issueNumber}/comments`
            );

            setComments(Array.isArray(response) ? response : []);
        } catch (err) {
            console.error(err);
            setComments([]);
        }
    }

    async function createComment(event) {
        event.preventDefault();

        if (!selectedIssue || !commentBody.trim()) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/comments`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        body: commentBody.trim()
                    })
                }
            );

            setCommentBody("");

            await loadComments(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to create comment."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function updateComment(commentId) {
        if (!editingCommentBody.trim()) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/comments/${commentId}`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        body: editingCommentBody.trim()
                    })
                }
            );

            setEditingCommentId(null);
            setEditingCommentBody("");

            await loadComments(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to update comment."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function deleteComment(commentId) {
        if (!window.confirm("Delete this comment?")) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/comments/${commentId}`,
                {
                    method: "DELETE"
                }
            );

            await loadComments(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to delete comment."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    // =========================================================
    // LABELS
    // =========================================================

    async function loadLabels(issueNumber) {
        try {
            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues/${issueNumber}/labels`
            );

            setLabels(Array.isArray(response) ? response : []);
        } catch (err) {
            console.error(err);
            setLabels([]);
        }
    }

    async function addLabel() {
        if (!selectedIssue || !labelInput.trim()) {
            return;
        }

        const currentLabels = labels
            .map((label) =>
                typeof label === "string"
                    ? label
                    : label?.name
            )
            .filter(Boolean);

        const newLabel = labelInput.trim();

        if (currentLabels.includes(newLabel)) {
            setLabelInput("");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/labels`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        labels: [newLabel]
                    })
                }
            );

            setLabelInput("");

            await loadLabels(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to add label."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function removeLabel(labelName) {
        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/labels/${encodeURIComponent(labelName)}`,
                {
                    method: "DELETE"
                }
            );

            await loadLabels(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to remove label."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function replaceLabels() {
        if (!selectedIssue) {
            return;
        }

        const replacement = window.prompt(
            "Enter labels separated by commas:",
            labels
                .map((label) =>
                    typeof label === "string"
                        ? label
                        : label?.name
                )
                .filter(Boolean)
                .join(", ")
        );

        if (replacement === null) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/labels`,
                {
                    method: "PUT",
                    body: JSON.stringify({
                        labels: parseListInput(replacement)
                    })
                }
            );

            await loadLabels(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to replace labels."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    // =========================================================
    // ASSIGNEES
    // =========================================================

    async function loadAssignees(issueNumber) {
        try {
            const response = await apiRequest(
                `/api/projects/${projectId}/github/issues/${issueNumber}/assignees`
            );

            setAssignees(
                Array.isArray(response) ? response : []
            );
        } catch (err) {
            console.error(err);
            setAssignees([]);
        }
    }

    async function addAssignee() {
        if (!selectedIssue || !assigneeInput.trim()) {
            return;
        }

        const username = assigneeInput.trim();

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/assignees`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        assignees: [username]
                    })
                }
            );

            setAssigneeInput("");

            await loadAssignees(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to add assignee."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function removeAssignee(assignee) {
        const username =
            typeof assignee === "string"
                ? assignee
                : assignee?.login;

        if (!username) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/assignees/${encodeURIComponent(username)}`,
                {
                    method: "DELETE"
                }
            );

            await loadAssignees(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to remove assignee."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function replaceAssignees() {
        if (!selectedIssue) {
            return;
        }

        const replacement = window.prompt(
            "Enter GitHub usernames separated by commas:",
            assignees
                .map((assignee) =>
                    typeof assignee === "string"
                        ? assignee
                        : assignee?.login
                )
                .filter(Boolean)
                .join(", ")
        );

        if (replacement === null) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/issues/${selectedIssue.number}/assignees`,
                {
                    method: "PUT",
                    body: JSON.stringify({
                        assignees: parseListInput(replacement)
                    })
                }
            );

            await loadAssignees(selectedIssue.number);
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to replace assignees."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    // =========================================================
    // MILESTONES
    // =========================================================

    async function loadMilestones() {
        try {
            const response = await apiRequest(
                `/api/projects/${projectId}/github/milestones?state=${milestoneState}`
            );

            setMilestones(
                Array.isArray(response) ? response : []
            );
        } catch (err) {
            console.error(err);
            setMilestones([]);
        }
    }

    async function createMilestone(event) {
        event.preventDefault();

        if (!milestoneForm.title.trim()) {
            setError("Milestone title is required.");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const payload = {
                title: milestoneForm.title.trim(),
                description: milestoneForm.description,
                state: milestoneForm.state,
                dueOn: milestoneForm.dueOn || null
            };

            await apiRequest(
                `/api/projects/${projectId}/github/milestones`,
                {
                    method: "POST",
                    body: JSON.stringify(payload)
                }
            );

            setMilestoneForm({
                title: "",
                description: "",
                state: "open",
                dueOn: ""
            });

            setShowMilestoneForm(false);

            await loadMilestones();
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to create milestone."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function editMilestone(milestone) {
        const milestoneNumber =
            milestone?.number ??
            milestone?.milestoneNumber ??
            milestone?.id;

        if (!milestoneNumber) {
            return;
        }

        setEditingMilestoneNumber(milestoneNumber);

        setMilestoneForm({
            title: milestone?.title || "",
            description: milestone?.description || "",
            state: milestone?.state || "open",
            dueOn: milestone?.dueOn || ""
        });
    }

    async function updateMilestone(event) {
        event.preventDefault();

        if (!editingMilestoneNumber) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/milestones/${editingMilestoneNumber}`,
                {
                    method: "PATCH",
                    body: JSON.stringify({
                        title: milestoneForm.title,
                        description: milestoneForm.description,
                        state: milestoneForm.state,
                        dueOn: milestoneForm.dueOn || null
                    })
                }
            );

            setEditingMilestoneNumber(null);

            setMilestoneForm({
                title: "",
                description: "",
                state: "open",
                dueOn: ""
            });

            await loadMilestones();
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to update milestone."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function deleteMilestone(milestone) {
        const milestoneNumber =
            milestone?.number ??
            milestone?.milestoneNumber ??
            milestone?.id;

        if (!milestoneNumber) {
            return;
        }

        if (!window.confirm("Delete this milestone?")) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            await apiRequest(
                `/api/projects/${projectId}/github/milestones/${milestoneNumber}`,
                {
                    method: "DELETE"
                }
            );

            await loadMilestones();
        } catch (err) {
            console.error(err);
            setError(
                getErrorMessage(
                    err,
                    "Failed to delete milestone."
                )
            );
        } finally {
            setActionLoading(false);
        }
    }

    // =========================================================
    // INITIAL LOAD
    // =========================================================

    useEffect(() => {
        if (!projectId) {
            return;
        }

        loadIssues();
        loadMilestones();
    }, [projectId, stateFilter, milestoneState]);

    useEffect(() => {

        const controller = new AbortController();

        setSelectedIssue(null);
        setComments([]);
        setLabels([]);
        setAssignees([]);

        setShowEditForm(false);
        setCommentBody("");
        setEditingCommentId(null);
        setEditingCommentBody("");
        setLabelInput("");
        setAssigneeInput("");

        setDetailsLoading(false);
        setError("");

        if (invalidIssueNumber) {

            setError("Invalid GitHub issue number.");

        } else if (requestedIssueNumber !== null) {

            loadIssueDetails(
                requestedIssueNumber,
                controller.signal
            );
        }

        return () => {
            controller.abort();
        };

    }, [
        projectId,
        requestedIssueNumber,
        invalidIssueNumber
    ]);


    // =========================================================
    // RENDER
    // =========================================================

    return (
        <section
            style={{
                marginTop: "24px",
                padding: "20px",
                border: "1px solid #ddd",
                borderRadius: "10px",
                background: "#fff"
            }}
        >
            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: "12px",
                    flexWrap: "wrap"
                }}
            >
                <div>
                    <h2 style={{ margin: 0 }}>
                        GitHub Issues
                    </h2>

                    <p
                        style={{
                            marginTop: "6px",
                            color: "#666"
                        }}
                    >
                        Manage issues, comments, labels,
                        assignees and milestones.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={() =>
                        setShowCreateForm(!showCreateForm)
                    }
                >
                    {showCreateForm
                        ? "Cancel"
                        : "Create Issue"}
                </button>
            </div>

            {error && (
                <div
                    style={{
                        marginTop: "12px",
                        padding: "10px",
                        borderRadius: "6px",
                        background: "#ffe5e5",
                        color: "#b00020"
                    }}
                >
                    {error}
                </div>
            )}

            {showCreateForm && (
                <form
                    onSubmit={createIssue}
                    style={{
                        marginTop: "20px",
                        padding: "16px",
                        border: "1px solid #ddd",
                        borderRadius: "8px"
                    }}
                >
                    <h3>Create Issue</h3>

                    <input
                        type="text"
                        placeholder="Issue title"
                        value={createForm.title}
                        onChange={(event) =>
                            setCreateForm({
                                ...createForm,
                                title: event.target.value
                            })
                        }
                        style={{
                            width: "100%",
                            marginBottom: "10px",
                            padding: "8px"
                        }}
                    />

                    <textarea
                        placeholder="Description"
                        value={createForm.description}
                        onChange={(event) =>
                            setCreateForm({
                                ...createForm,
                                description:
                                event.target.value
                            })
                        }
                        rows={5}
                        style={{
                            width: "100%",
                            marginBottom: "10px",
                            padding: "8px"
                        }}
                    />

                    <input
                        type="text"
                        placeholder="Labels separated by commas"
                        value={createForm.labels}
                        onChange={(event) =>
                            setCreateForm({
                                ...createForm,
                                labels: event.target.value
                            })
                        }
                        style={{
                            width: "100%",
                            marginBottom: "10px",
                            padding: "8px"
                        }}
                    />

                    <button
                        type="submit"
                        disabled={actionLoading}
                    >
                        {actionLoading
                            ? "Creating..."
                            : "Create Issue"}
                    </button>
                </form>
            )}

            <div
                style={{
                    marginTop: "20px",
                    display: "flex",
                    gap: "8px",
                    alignItems: "center"
                }}
            >
                <label>
                    State:
                </label>

                <select
                    value={stateFilter}
                    disabled={actionLoading}
                    onChange={(event) =>
                        updateParams({
                            issueState: event.target.value,
                            issue: null
                        })
                    }
                >
                    <option value="open">
                        Open
                    </option>
                    <option value="closed">
                        Closed
                    </option>
                    <option value="all">
                        All
                    </option>
                </select>
            </div>

            {loading ? (
                <p>Loading issues...</p>
            ) : issues.length === 0 ? (
                <p>No issues found.</p>
            ) : (
                <div
                    style={{
                        marginTop: "16px",
                        display: "grid",
                        gap: "10px"
                    }}
                >
                    {issues.map((issue) => (
                        <button
                            key={issue.number}
                            type="button"
                            onClick={() =>
                                updateParams({
                                    issue: issue.number
                                })
                            }
                            disabled={actionLoading}
                            style={{
                                textAlign: "left",
                                padding: "14px",
                                border:
                                    "1px solid #ddd",
                                borderRadius: "8px",
                                background: "#fff",
                                cursor: "pointer"
                            }}
                        >
                            <strong>
                                #{issue.number}{" "}
                                {issue.title}
                            </strong>

                            <div
                                style={{
                                    marginTop: "6px",
                                    color: "#666"
                                }}
                            >
                                State:{" "}
                                {issue.state || "unknown"}
                            </div>
                        </button>
                    ))}
                </div>
            )}
            {requestedIssueNumber !== null && (

                <div style={{ marginTop: "16px" }}>

                    <button
                        type="button"
                        disabled={actionLoading}
                        onClick={() =>
                            updateParams({
                                issue: null
                            })
                        }
                    >
                        Close Issue Details
                    </button>

                    {detailsLoading && !selectedIssue && (
                        <p>Loading issue details...</p>
                    )}

                </div>
            )}
            {selectedIssue &&
                Number(selectedIssue.number) === requestedIssueNumber &&
                !invalidIssueNumber && (
                <div
                    style={{
                        marginTop: "24px",
                        paddingTop: "20px",
                        borderTop:
                            "1px solid #ddd"
                    }}
                >
                    {detailsLoading ? (
                        <p>
                            Loading issue details...
                        </p>
                    ) : (
                        <>
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent:
                                        "space-between",
                                    alignItems:
                                        "flex-start",
                                    gap: "12px"
                                }}
                            >
                                <div>
                                    <h3>
                                        #
                                        {
                                            selectedIssue.number
                                        }{" "}
                                        {
                                            selectedIssue.title
                                        }
                                    </h3>

                                    <p>
                                        State:{" "}
                                        {
                                            selectedIssue.state
                                        }
                                    </p>

                                    {selectedIssue.htmlUrl && (
                                        <a
                                            href={
                                                selectedIssue.htmlUrl
                                            }
                                            target="_blank"
                                            rel="noreferrer"
                                        >
                                            Open on GitHub
                                        </a>
                                    )}
                                </div>

                                <button
                                    type="button"
                                    onClick={() =>
                                        setShowEditForm(
                                            !showEditForm
                                        )
                                    }
                                >
                                    {showEditForm
                                        ? "Cancel Edit"
                                        : "Edit Issue"}
                                </button>
                            </div>

                            {showEditForm && (
                                <form
                                    onSubmit={updateIssue}
                                    style={{
                                        marginTop:
                                            "16px",
                                        padding:
                                            "16px",
                                        border:
                                            "1px solid #ddd",
                                        borderRadius:
                                            "8px"
                                    }}
                                >
                                    <h4>
                                        Edit Issue
                                    </h4>

                                    <input
                                        type="text"
                                        value={
                                            updateForm.title
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setUpdateForm({
                                                ...updateForm,
                                                title:
                                                event
                                                    .target
                                                    .value
                                            })
                                        }
                                        style={{
                                            width:
                                                "100%",
                                            marginBottom:
                                                "10px",
                                            padding:
                                                "8px"
                                        }}
                                    />

                                    <textarea
                                        value={
                                            updateForm.description
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setUpdateForm({
                                                ...updateForm,
                                                description:
                                                event
                                                    .target
                                                    .value
                                            })
                                        }
                                        rows={5}
                                        style={{
                                            width:
                                                "100%",
                                            marginBottom:
                                                "10px",
                                            padding:
                                                "8px"
                                        }}
                                    />

                                    <select
                                        value={
                                            updateForm.state
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setUpdateForm({
                                                ...updateForm,
                                                state:
                                                event
                                                    .target
                                                    .value
                                            })
                                        }
                                        style={{
                                            marginBottom:
                                                "10px",
                                            padding:
                                                "8px"
                                        }}
                                    >
                                        <option value="open">
                                            Open
                                        </option>
                                        <option value="closed">
                                            Closed
                                        </option>
                                    </select>

                                    <input
                                        type="text"
                                        placeholder="Labels separated by commas"
                                        value={
                                            updateForm.labels
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setUpdateForm({
                                                ...updateForm,
                                                labels:
                                                event
                                                    .target
                                                    .value
                                            })
                                        }
                                        style={{
                                            width:
                                                "100%",
                                            marginBottom:
                                                "10px",
                                            padding:
                                                "8px"
                                        }}
                                    />

                                    <button
                                        type="submit"
                                        disabled={
                                            actionLoading
                                        }
                                    >
                                        Save Changes
                                    </button>
                                </form>
                            )}

                            <div
                                style={{
                                    marginTop: "20px"
                                }}
                            >
                                <h4>
                                    Description
                                </h4>

                                <p>
                                    {selectedIssue.description ||
                                        "No description."}
                                </p>
                            </div>

                            {/* COMMENTS */}

                            <div
                                style={{
                                    marginTop: "24px"
                                }}
                            >
                                <h4>
                                    Comments
                                </h4>

                                <form
                                    onSubmit={
                                        createComment
                                    }
                                >
                                    <textarea
                                        placeholder="Write a comment..."
                                        value={
                                            commentBody
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setCommentBody(
                                                event
                                                    .target
                                                    .value
                                            )
                                        }
                                        rows={3}
                                        style={{
                                            width:
                                                "100%",
                                            padding:
                                                "8px"
                                        }}
                                    />

                                    <button
                                        type="submit"
                                        disabled={
                                            actionLoading
                                        }
                                        style={{
                                            marginTop:
                                                "8px"
                                        }}
                                    >
                                        Add Comment
                                    </button>
                                </form>

                                <div
                                    style={{
                                        marginTop:
                                            "14px"
                                    }}
                                >
                                    {comments.length ===
                                    0 ? (
                                        <p>
                                            No comments.
                                        </p>
                                    ) : (
                                        comments.map(
                                            (
                                                comment
                                            ) => {
                                                const commentId =
                                                    comment.id ??
                                                    comment.commentId;

                                                return (
                                                    <div
                                                        key={
                                                            commentId
                                                        }
                                                        style={{
                                                            padding:
                                                                "12px",
                                                            marginBottom:
                                                                "10px",
                                                            border:
                                                                "1px solid #ddd",
                                                            borderRadius:
                                                                "8px"
                                                        }}
                                                    >
                                                        {editingCommentId ===
                                                        commentId ? (
                                                            <>
                                                                <textarea
                                                                    value={
                                                                        editingCommentBody
                                                                    }
                                                                    onChange={(
                                                                        event
                                                                    ) =>
                                                                        setEditingCommentBody(
                                                                            event
                                                                                .target
                                                                                .value
                                                                        )
                                                                    }
                                                                    rows={
                                                                        3
                                                                    }
                                                                    style={{
                                                                        width:
                                                                            "100%",
                                                                        padding:
                                                                            "8px"
                                                                    }}
                                                                />

                                                                <button
                                                                    type="button"
                                                                    onClick={() =>
                                                                        updateComment(
                                                                            commentId
                                                                        )
                                                                    }
                                                                    disabled={
                                                                        actionLoading
                                                                    }
                                                                >
                                                                    Save
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    onClick={() => {
                                                                        setEditingCommentId(
                                                                            null
                                                                        );
                                                                        setEditingCommentBody(
                                                                            ""
                                                                        );
                                                                    }}
                                                                    style={{
                                                                        marginLeft:
                                                                            "8px"
                                                                    }}
                                                                >
                                                                    Cancel
                                                                </button>
                                                            </>
                                                        ) : (
                                                            <>
                                                                <p>
                                                                    {comment.body}
                                                                </p>

                                                                <button
                                                                    type="button"
                                                                    onClick={() => {
                                                                        setEditingCommentId(
                                                                            commentId
                                                                        );
                                                                        setEditingCommentBody(
                                                                            comment.body ||
                                                                            ""
                                                                        );
                                                                    }}
                                                                >
                                                                    Edit
                                                                </button>

                                                                <button
                                                                    type="button"
                                                                    onClick={() =>
                                                                        deleteComment(
                                                                            commentId
                                                                        )
                                                                    }
                                                                    style={{
                                                                        marginLeft:
                                                                            "8px"
                                                                    }}
                                                                >
                                                                    Delete
                                                                </button>
                                                            </>
                                                        )}
                                                    </div>
                                                );
                                            }
                                        )
                                    )}
                                </div>
                            </div>

                            {/* LABELS */}

                            <div
                                style={{
                                    marginTop: "24px"
                                }}
                            >
                                <h4>
                                    Labels
                                </h4>

                                <div
                                    style={{
                                        display:
                                            "flex",
                                        gap: "8px",
                                        flexWrap:
                                            "wrap"
                                    }}
                                >
                                    {labels.map(
                                        (label) => {
                                            const name =
                                                typeof label ===
                                                "string"
                                                    ? label
                                                    : label?.name;

                                            if (!name) {
                                                return null;
                                            }

                                            return (
                                                <span
                                                    key={
                                                        name
                                                    }
                                                    style={{
                                                        padding:
                                                            "5px 9px",
                                                        border:
                                                            "1px solid #ccc",
                                                        borderRadius:
                                                            "15px"
                                                    }}
                                                >
                                                    {name}

                                                    <button
                                                        type="button"
                                                        onClick={() =>
                                                            removeLabel(
                                                                name
                                                            )
                                                        }
                                                        style={{
                                                            marginLeft:
                                                                "6px"
                                                        }}
                                                    >
                                                        ×
                                                    </button>
                                                </span>
                                            );
                                        }
                                    )}
                                </div>

                                <div
                                    style={{
                                        marginTop:
                                            "10px"
                                    }}
                                >
                                    <input
                                        type="text"
                                        placeholder="Label name"
                                        value={
                                            labelInput
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setLabelInput(
                                                event
                                                    .target
                                                    .value
                                            )
                                        }
                                    />

                                    <button
                                        type="button"
                                        onClick={
                                            addLabel
                                        }
                                        disabled={
                                            actionLoading
                                        }
                                        style={{
                                            marginLeft:
                                                "8px"
                                        }}
                                    >
                                        Add Label
                                    </button>

                                    <button
                                        type="button"
                                        onClick={
                                            replaceLabels
                                        }
                                        style={{
                                            marginLeft:
                                                "8px"
                                        }}
                                    >
                                        Replace All
                                    </button>
                                </div>
                            </div>

                            {/* ASSIGNEES */}

                            <div
                                style={{
                                    marginTop: "24px"
                                }}
                            >
                                <h4>
                                    Assignees
                                </h4>

                                <div>
                                    {assignees.map(
                                        (
                                            assignee
                                        ) => {
                                            const username =
                                                typeof assignee ===
                                                "string"
                                                    ? assignee
                                                    : assignee?.login;

                                            if (
                                                !username
                                            ) {
                                                return null;
                                            }

                                            return (
                                                <span
                                                    key={
                                                        username
                                                    }
                                                    style={{
                                                        display:
                                                            "inline-block",
                                                        marginRight:
                                                            "8px",
                                                        marginBottom:
                                                            "8px",
                                                        padding:
                                                            "5px 9px",
                                                        border:
                                                            "1px solid #ccc",
                                                        borderRadius:
                                                            "15px"
                                                    }}
                                                >
                                                    {username}

                                                    <button
                                                        type="button"
                                                        onClick={() =>
                                                            removeAssignee(
                                                                username
                                                            )
                                                        }
                                                        style={{
                                                            marginLeft:
                                                                "6px"
                                                        }}
                                                    >
                                                        ×
                                                    </button>
                                                </span>
                                            );
                                        }
                                    )}
                                </div>

                                <div>
                                    <input
                                        type="text"
                                        placeholder="GitHub username"
                                        value={
                                            assigneeInput
                                        }
                                        onChange={(
                                            event
                                        ) =>
                                            setAssigneeInput(
                                                event
                                                    .target
                                                    .value
                                            )
                                        }
                                    />

                                    <button
                                        type="button"
                                        onClick={
                                            addAssignee
                                        }
                                        disabled={
                                            actionLoading
                                        }
                                        style={{
                                            marginLeft:
                                                "8px"
                                        }}
                                    >
                                        Add Assignee
                                    </button>

                                    <button
                                        type="button"
                                        onClick={
                                            replaceAssignees
                                        }
                                        style={{
                                            marginLeft:
                                                "8px"
                                        }}
                                    >
                                        Replace All
                                    </button>
                                </div>
                            </div>
                        </>
                    )}
                </div>
            )}

            {/* MILESTONES */}

            <div
                style={{
                    marginTop: "30px",
                    paddingTop: "20px",
                    borderTop: "1px solid #ddd"
                }}
            >
                <div
                    style={{
                        display: "flex",
                        justifyContent:
                            "space-between",
                        alignItems: "center"
                    }}
                >
                    <h3>
                        Milestones
                    </h3>

                    <button
                        type="button"
                        onClick={() => {
                            setEditingMilestoneNumber(
                                null
                            );
                            setMilestoneForm({
                                title: "",
                                description: "",
                                state: "open",
                                dueOn: ""
                            });
                            setShowMilestoneForm(
                                !showMilestoneForm
                            );
                        }}
                    >
                        {showMilestoneForm
                            ? "Cancel"
                            : "Create Milestone"}
                    </button>
                </div>

                <div
                    style={{
                        marginTop: "10px"
                    }}
                >
                    <select
                        value={milestoneState}
                        onChange={(event) =>
                            setMilestoneState(
                                event.target.value
                            )
                        }
                    >
                        <option value="open">
                            Open
                        </option>
                        <option value="closed">
                            Closed
                        </option>
                        <option value="all">
                            All
                        </option>
                    </select>
                </div>

                {(showMilestoneForm ||
                    editingMilestoneNumber) && (
                    <form
                        onSubmit={
                            editingMilestoneNumber
                                ? updateMilestone
                                : createMilestone
                        }
                        style={{
                            marginTop: "15px",
                            padding: "15px",
                            border:
                                "1px solid #ddd",
                            borderRadius: "8px"
                        }}
                    >
                        <h4>
                            {editingMilestoneNumber
                                ? "Edit Milestone"
                                : "Create Milestone"}
                        </h4>

                        <input
                            type="text"
                            placeholder="Milestone title"
                            value={
                                milestoneForm.title
                            }
                            onChange={(event) =>
                                setMilestoneForm({
                                    ...milestoneForm,
                                    title:
                                    event.target
                                        .value
                                })
                            }
                            style={{
                                width: "100%",
                                marginBottom:
                                    "10px",
                                padding: "8px"
                            }}
                        />

                        <textarea
                            placeholder="Description"
                            value={
                                milestoneForm.description
                            }
                            onChange={(event) =>
                                setMilestoneForm({
                                    ...milestoneForm,
                                    description:
                                    event.target
                                        .value
                                })
                            }
                            rows={4}
                            style={{
                                width: "100%",
                                marginBottom:
                                    "10px",
                                padding: "8px"
                            }}
                        />

                        <select
                            value={
                                milestoneForm.state
                            }
                            onChange={(event) =>
                                setMilestoneForm({
                                    ...milestoneForm,
                                    state:
                                    event.target
                                        .value
                                })
                            }
                            style={{
                                marginBottom:
                                    "10px",
                                padding: "8px"
                            }}
                        >
                            <option value="open">
                                Open
                            </option>
                            <option value="closed">
                                Closed
                            </option>
                        </select>

                        <input
                            type="datetime-local"
                            value={
                                milestoneForm.dueOn
                            }
                            onChange={(event) =>
                                setMilestoneForm({
                                    ...milestoneForm,
                                    dueOn:
                                    event.target
                                        .value
                                })
                            }
                            style={{
                                display: "block",
                                marginBottom:
                                    "10px",
                                padding: "8px"
                            }}
                        />

                        <button
                            type="submit"
                            disabled={
                                actionLoading
                            }
                        >
                            {editingMilestoneNumber
                                ? "Update Milestone"
                                : "Create Milestone"}
                        </button>
                    </form>
                )}

                <div
                    style={{
                        marginTop: "15px"
                    }}
                >
                    {milestones.length === 0 ? (
                        <p>
                            No milestones found.
                        </p>
                    ) : (
                        milestones.map(
                            (milestone) => {
                                const milestoneNumber =
                                    milestone?.number ??
                                    milestone?.milestoneNumber ??
                                    milestone?.id;

                                return (
                                    <div
                                        key={
                                            milestoneNumber
                                        }
                                        style={{
                                            padding:
                                                "12px",
                                            marginBottom:
                                                "10px",
                                            border:
                                                "1px solid #ddd",
                                            borderRadius:
                                                "8px"
                                        }}
                                    >
                                        <strong>
                                            {
                                                milestone.title
                                            }
                                        </strong>

                                        <div>
                                            State:{" "}
                                            {
                                                milestone.state
                                            }
                                        </div>

                                        {milestone.description && (
                                            <p>
                                                {
                                                    milestone.description
                                                }
                                            </p>
                                        )}

                                        {milestone.dueOn && (
                                            <div>
                                                Due:{" "}
                                                {
                                                    milestone.dueOn
                                                }
                                            </div>
                                        )}

                                        <button
                                            type="button"
                                            onClick={() =>
                                                editMilestone(
                                                    milestone
                                                )
                                            }
                                        >
                                            Edit
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                deleteMilestone(
                                                    milestone
                                                )
                                            }
                                            style={{
                                                marginLeft:
                                                    "8px"
                                            }}
                                        >
                                            Delete
                                        </button>
                                    </div>
                                );
                            }
                        )
                    )}
                </div>
            </div>
        </section>
    );
}

export default GitHubIssues;