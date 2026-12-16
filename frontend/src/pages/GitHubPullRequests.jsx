import { useEffect, useMemo, useState } from "react";
import { apiRequest } from "../api/api";
import {
    useQueryNavigation,
    readEnumParam,
    readIdParam
} from "../routes/queryParams";

function GitHubPullRequests({ projectId }) {
    const { params, updateParams } =
        useQueryNavigation();

    const requestedPullNumber = readIdParam(
        params,
        "pr"
    );

    const state = readEnumParam(
        params,
        "prState",
        ["open", "closed", "all"],
        "open"
    );

    const invalidPullNumber =
        params.has("pr") &&
        requestedPullNumber === null;
    const [pullRequests, setPullRequests] = useState([]);
    const [selectedPull, setSelectedPull] = useState(null);
    const [loading, setLoading] = useState(false);
    const [detailsLoading, setDetailsLoading] = useState(false);
    const [error, setError] = useState("");

    const [showCreateForm, setShowCreateForm] = useState(false);
    const [showUpdateForm, setShowUpdateForm] = useState(false);
    const [showMergeForm, setShowMergeForm] = useState(false);
    const [showReviewForm, setShowReviewForm] = useState(false);

    const [files, setFiles] = useState([]);
    const [reviews, setReviews] = useState([]);

    const [filesLoading, setFilesLoading] = useState(false);
    const [reviewsLoading, setReviewsLoading] = useState(false);

    const [actionLoading, setActionLoading] = useState(false);

    const [createForm, setCreateForm] = useState({
        title: "",
        description: "",
        headBranch: "",
        baseBranch: "main",
        draft: false,
        maintainerCanModify: false
    });

    const [updateForm, setUpdateForm] = useState({
        title: "",
        description: "",
        baseBranch: "",
        state: "open",
        draft: false
    });

    const [reviewForm, setReviewForm] = useState({
        commitId: "",
        body: "",
        event: "COMMENT"
    });

    const [mergeForm, setMergeForm] = useState({
        mergeMethod: "merge",
        commitTitle: "",
        commitMessage: ""
    });

    const [inlineComment, setInlineComment] = useState({
        path: "",
        body: "",
        position: "",
        line: "",
        side: "RIGHT",
        startLine: "",
        startSide: "RIGHT"
    });

    const [reviewComments, setReviewComments] = useState([]);

    const filteredFiles = useMemo(() => {
        return files || [];
    }, [files]);

    useEffect(() => {
        if (projectId) {
            loadPullRequests();
        }
    }, [projectId, state]);


    useEffect(() => {

        const controller = new AbortController();

        setSelectedPull(null);
        setFiles([]);
        setReviews([]);

        setShowUpdateForm(false);
        setShowMergeForm(false);
        setShowReviewForm(false);

        setReviewComments([]);

        setReviewForm({
            commitId: "",
            body: "",
            event: "COMMENT"
        });

        setMergeForm({
            mergeMethod: "merge",
            commitTitle: "",
            commitMessage: ""
        });

        setInlineComment({
            path: "",
            body: "",
            position: "",
            line: "",
            side: "RIGHT",
            startLine: "",
            startSide: "RIGHT"
        });

        setDetailsLoading(false);
        setFilesLoading(false);
        setReviewsLoading(false);
        setError("");

        if (invalidPullNumber) {

            setError("Invalid GitHub pull request number.");

        } else if (
            projectId &&
            requestedPullNumber !== null
        ) {

            loadPullRequestDetails(
                requestedPullNumber,
                controller.signal
            );
        }

        return () => {
            controller.abort();
        };

    }, [
        projectId,
        requestedPullNumber,
        invalidPullNumber
    ]);

    async function loadPullRequests() {
        try {
            setLoading(true);
            setError("");

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls?state=${state}`
            );

            setPullRequests(response?.pullRequests || []);
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to load pull requests."
            );
        } finally {
            setLoading(false);
        }
    }


    async function loadPullRequestDetails(
        pullNumber,
        signal
    ) {

        const options = signal
            ? { signal }
            : {};

        try {

            setDetailsLoading(true);
            setError("");

            const base =
                `/api/projects/${projectId}/github/pulls/${pullNumber}`;

            const response = await apiRequest(
                base,
                options
            );

            if (signal?.aborted) {
                return;
            }

            if (
                !response ||
                Number(response.number) !== Number(pullNumber)
            ) {
                throw new Error(
                    "The requested pull request is unavailable."
                );
            }

            setSelectedPull(response);

            setUpdateForm({
                title: response.title || "",
                description: response.description || "",
                baseBranch: response.baseBranch || "",
                state: response.state || "open",
                draft: Boolean(response.draft)
            });

            setReviewForm({
                commitId: response.headSha || "",
                body: "",
                event: "COMMENT"
            });

            setFilesLoading(true);
            setReviewsLoading(true);

            const results = await Promise.allSettled([
                apiRequest(`${base}/files`, options),
                apiRequest(`${base}/reviews`, options)
            ]);

            if (signal?.aborted) {
                return;
            }

            const getArray = result =>
                result.status === "fulfilled" &&
                Array.isArray(result.value)
                    ? result.value
                    : [];

            setFiles(getArray(results[0]));
            setReviews(getArray(results[1]));

            if (
                results.some(
                    result => result.status === "rejected"
                )
            ) {
                setError(
                    "Some pull request information could not be loaded."
                );
            }

        } catch (err) {

            if (signal?.aborted) {
                return;
            }

            setSelectedPull(null);
            setFiles([]);
            setReviews([]);

            setError(
                err?.message ||
                "Failed to load pull request details."
            );

        } finally {

            if (!signal?.aborted) {
                setDetailsLoading(false);
                setFilesLoading(false);
                setReviewsLoading(false);
            }
        }
    }

    async function loadPullRequestFiles(pullNumber) {
        try {
            setFilesLoading(true);

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls/${pullNumber}/files`
            );

            setFiles(response || []);
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to load changed files."
            );
        } finally {
            setFilesLoading(false);
        }
    }

    async function loadPullRequestReviews(pullNumber) {
        try {
            setReviewsLoading(true);

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls/${pullNumber}/reviews`
            );

            setReviews(response || []);
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to load reviews."
            );
        } finally {
            setReviewsLoading(false);
        }
    }

    async function createPullRequest(event) {
        event.preventDefault();

        if (!createForm.title.trim()) {
            setError("Pull request title is required.");
            return;
        }

        if (!createForm.headBranch.trim()) {
            setError("Head branch is required.");
            return;
        }

        if (!createForm.baseBranch.trim()) {
            setError("Base branch is required.");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls`,
                {
                    method: "POST",
                    body: JSON.stringify(createForm)
                }
            );
            setCreateForm({
                title: "",
                description: "",
                headBranch: "",
                baseBranch: "main",
                draft: false,
                maintainerCanModify: false
            });

            setShowCreateForm(false);

            await loadPullRequests();
            if (response?.number) {
                updateParams({
                    pr: response.number
                });
            }
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to create pull request."
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function updatePullRequest(event) {
        event.preventDefault();

        if (!selectedPull) {
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const payload = {
                title: updateForm.title,
                description: updateForm.description,
                baseBranch: updateForm.baseBranch,
                state: updateForm.state,
                draft: updateForm.draft
            };

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls/${selectedPull.number}`,
                {
                    method: "PATCH",
                    body: JSON.stringify(payload)
                }
            );

            setSelectedPull(response);
            setShowUpdateForm(false);

            await loadPullRequests();
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to update pull request."
            );
        } finally {
            setActionLoading(false);
        }
    }

    function addInlineComment() {
        if (!inlineComment.path.trim()) {
            setError("File path is required for an inline comment.");
            return;
        }

        if (!inlineComment.body.trim()) {
            setError("Comment body is required.");
            return;
        }

        const comment = {
            path: inlineComment.path,
            body: inlineComment.body,
            position: inlineComment.position
                ? Number(inlineComment.position)
                : null,
            line: inlineComment.line
                ? Number(inlineComment.line)
                : null,
            side: inlineComment.side,
            startLine: inlineComment.startLine
                ? Number(inlineComment.startLine)
                : null,
            startSide: inlineComment.startLine
                ? inlineComment.startSide
                : null
        };

        setReviewComments((previous) => [
            ...previous,
            comment
        ]);

        setInlineComment({
            path: "",
            body: "",
            position: "",
            line: "",
            side: "RIGHT",
            startLine: "",
            startSide: "RIGHT"
        });

        setError("");
    }

    function removeInlineComment(index) {
        setReviewComments((previous) =>
            previous.filter((_, commentIndex) =>
                commentIndex !== index
            )
        );
    }

    async function submitReview(event) {
        event.preventDefault();

        if (!selectedPull) {
            return;
        }

        if (!reviewForm.event) {
            setError("Review event is required.");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const payload = {
                commitId: reviewForm.commitId || null,
                body: reviewForm.body || "",
                event: reviewForm.event,
                comments:
                    reviewComments.length > 0
                        ? reviewComments
                        : null
            };

            await apiRequest(
                `/api/projects/${projectId}/github/pulls/${selectedPull.number}/reviews`,
                {
                    method: "POST",
                    body: JSON.stringify(payload)
                }
            );

            setReviewForm({
                commitId: selectedPull.headSha || "",
                body: "",
                event: "COMMENT"
            });

            setReviewComments([]);
            setShowReviewForm(false);

            await loadPullRequestReviews(selectedPull.number);
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to submit review."
            );
        } finally {
            setActionLoading(false);
        }
    }

    async function mergePullRequest(event) {
        event.preventDefault();

        if (!selectedPull) {
            return;
        }

        if (!mergeForm.mergeMethod.trim()) {
            setError("Merge method is required.");
            return;
        }

        try {
            setActionLoading(true);
            setError("");

            const response = await apiRequest(
                `/api/projects/${projectId}/github/pulls/${selectedPull.number}/merge`,
                {
                    method: "PUT",
                    body: JSON.stringify(mergeForm)
                }
            );

            if (response?.merged) {
                setShowMergeForm(false);

                await loadPullRequestDetails(
                    selectedPull.number
                );

                await loadPullRequests();
            } else {
                setError(
                    response?.message ||
                    "Pull request was not merged."
                );
            }
        } catch (err) {
            console.error(err);
            setError(
                err?.message ||
                "Failed to merge pull request."
            );
        } finally {
            setActionLoading(false);
        }
    }

    function closeDetails() {

        if (actionLoading) {
            return;
        }

        updateParams({
            pr: null
        });
    }

    function formatDate(value) {
        if (!value) {
            return "—";
        }

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return value;
        }

        return date.toLocaleString();
    }

    function getStateClass(pull) {
        if (pull?.mergedAt) {
            return "github-pr-state merged";
        }

        if (pull?.state === "closed") {
            return "github-pr-state closed";
        }

        return "github-pr-state open";
    }

    return (
        <div className="github-pull-requests">

            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: "12px",
                    marginBottom: "20px"
                }}
            >
                <div>
                    <h2 style={{ margin: 0 }}>
                        Pull Requests
                    </h2>

                    <p
                        style={{
                            marginTop: "6px",
                            color: "#666"
                        }}
                    >
                        Manage GitHub pull requests for this project.
                    </p>
                </div>

                <button
                    type="button"
                    onClick={() => setShowCreateForm(true)}
                >
                    + Create Pull Request
                </button>
            </div>

            {error && (
                <div
                    style={{
                        padding: "12px",
                        marginBottom: "16px",
                        borderRadius: "6px",
                        background: "#ffecec",
                        color: "#b00020"
                    }}
                >
                    {error}
                </div>
            )}

            <div
                style={{
                    display: "flex",
                    gap: "8px",
                    marginBottom: "20px"
                }}
            >
                {["open", "closed", "all"].map((option) => (
                    <button
                        key={option}
                        type="button"
                        onClick={() =>
                            updateParams({
                                prState: option,
                                pr: null
                            })
                        }
                        disabled={actionLoading}loadPullRequestDetails
                        style={{
                            fontWeight:
                                state === option
                                    ? "700"
                                    : "400"
                        }}
                    >
                        {option.charAt(0).toUpperCase() +
                            option.slice(1)}
                    </button>
                ))}

                <button
                    type="button"
                    onClick={loadPullRequests}
                    disabled={loading}
                >
                    {loading ? "Refreshing..." : "Refresh"}
                </button>
            </div>

            {loading ? (
                <p>Loading pull requests...</p>
            ) : pullRequests.length === 0 ? (
                <div
                    style={{
                        padding: "30px",
                        textAlign: "center",
                        border: "1px solid #ddd",
                        borderRadius: "8px"
                    }}
                >
                    No pull requests found.
                </div>
            ) : (
                <div
                    style={{
                        display: "grid",
                        gap: "12px"
                    }}
                >
                    {pullRequests.map((pull) => (
                        <div
                            key={pull.number}
                            style={{
                                border: "1px solid #ddd",
                                borderRadius: "8px",
                                padding: "16px",
                                cursor: "pointer"
                            }}
                            onClick={() =>
                                updateParams({
                                    pr: pull.number
                                })
                            }
                            disabled={actionLoading}
                        >
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    gap: "10px"
                                }}
                            >
                                <div>
                                    <h3 style={{ margin: 0 }}>
                                        #{pull.number} {pull.title}
                                    </h3>

                                    <p
                                        style={{
                                            margin:
                                                "8px 0",
                                            color: "#666"
                                        }}
                                    >
                                        {pull.headBranch}
                                        {" → "}
                                        {pull.baseBranch}
                                    </p>

                                    <small>
                                        By{" "}
                                        <strong>
                                            {pull.authorLogin ||
                                                "Unknown"}
                                        </strong>
                                        {" • "}
                                        {formatDate(
                                            pull.createdAt
                                        )}
                                    </small>
                                </div>

                                <div>
                                    <span
                                        className={getStateClass(
                                            pull
                                        )}
                                    >
                                        {pull.mergedAt
                                            ? "Merged"
                                            : pull.state}
                                    </span>

                                    {pull.draft && (
                                        <span
                                            style={{
                                                marginLeft:
                                                    "8px"
                                            }}
                                        >
                                            Draft
                                        </span>
                                    )}
                                </div>
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {showCreateForm && (
                <div
                    style={{
                        marginTop: "24px",
                        padding: "20px",
                        border: "1px solid #ddd",
                        borderRadius: "8px"
                    }}
                >
                    <h3>Create Pull Request</h3>

                    <form onSubmit={createPullRequest}>

                        <input
                            type="text"
                            placeholder="Title"
                            value={createForm.title}
                            onChange={(event) =>
                                setCreateForm({
                                    ...createForm,
                                    title: event.target.value
                                })
                            }
                            style={{
                                width: "100%",
                                marginBottom: "10px"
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
                                marginBottom: "10px"
                            }}
                        />

                        <input
                            type="text"
                            placeholder="Head branch"
                            value={createForm.headBranch}
                            onChange={(event) =>
                                setCreateForm({
                                    ...createForm,
                                    headBranch:
                                    event.target.value
                                })
                            }
                            style={{
                                width: "100%",
                                marginBottom: "10px"
                            }}
                        />

                        <input
                            type="text"
                            placeholder="Base branch"
                            value={createForm.baseBranch}
                            onChange={(event) =>
                                setCreateForm({
                                    ...createForm,
                                    baseBranch:
                                    event.target.value
                                })
                            }
                            style={{
                                width: "100%",
                                marginBottom: "10px"
                            }}
                        />

                        <label
                            style={{
                                display: "block",
                                marginBottom: "8px"
                            }}
                        >
                            <input
                                type="checkbox"
                                checked={createForm.draft}
                                onChange={(event) =>
                                    setCreateForm({
                                        ...createForm,
                                        draft:
                                        event.target.checked
                                    })
                                }
                            />
                            {" "}Draft
                        </label>

                        <label
                            style={{
                                display: "block",
                                marginBottom: "16px"
                            }}
                        >
                            <input
                                type="checkbox"
                                checked={
                                    createForm.maintainerCanModify
                                }
                                onChange={(event) =>
                                    setCreateForm({
                                        ...createForm,
                                        maintainerCanModify:
                                        event.target.checked
                                    })
                                }
                            />
                            {" "}Allow maintainer to modify
                        </label>

                        <button
                            type="submit"
                            disabled={actionLoading}
                        >
                            {actionLoading
                                ? "Creating..."
                                : "Create"}
                        </button>

                        <button
                            type="button"
                            onClick={() =>
                                setShowCreateForm(false)
                            }
                            style={{
                                marginLeft: "8px"
                            }}
                        >
                            Cancel
                        </button>
                    </form>
                </div>
            )}
            {requestedPullNumber !== null &&
                detailsLoading &&
                !selectedPull && (
                    <p>Loading pull request details...</p>
                )}
            {selectedPull &&
                Number(selectedPull.number) === requestedPullNumber &&
                !invalidPullNumber && (
                <div
                    style={{
                        marginTop: "28px",
                        padding: "20px",
                        border: "1px solid #ccc",
                        borderRadius: "8px"
                    }}
                >
                    {detailsLoading ? (
                        <p>Loading pull request...</p>
                    ) : (
                        <>
                            <div
                                style={{
                                    display: "flex",
                                    justifyContent:
                                        "space-between",
                                    gap: "16px"
                                }}
                            >
                                <div>
                                    <h2>
                                        #{selectedPull.number}{" "}
                                        {selectedPull.title}
                                    </h2>

                                    <p>
                                        {selectedPull.headBranch}
                                        {" → "}
                                        {selectedPull.baseBranch}
                                    </p>

                                    <p>
                                        State:{" "}
                                        <strong>
                                            {selectedPull.state}
                                        </strong>
                                        {selectedPull.draft &&
                                            " • Draft"}
                                    </p>
                                </div>

                                {selectedPull.authorAvatarUrl && (
                                    <img
                                        src={
                                            selectedPull.authorAvatarUrl
                                        }
                                        alt={
                                            selectedPull.authorLogin ||
                                            "Author"
                                        }
                                        width="50"
                                        height="50"
                                        style={{
                                            borderRadius:
                                                "50%"
                                        }}
                                    />
                                )}
                            </div>

                            <hr />

                            <p>
                                <strong>Author:</strong>{" "}
                                {selectedPull.authorLogin ||
                                    "Unknown"}
                            </p>

                            <p>
                                <strong>Created:</strong>{" "}
                                {formatDate(
                                    selectedPull.createdAt
                                )}
                            </p>

                            <p>
                                <strong>Updated:</strong>{" "}
                                {formatDate(
                                    selectedPull.updatedAt
                                )}
                            </p>

                            {selectedPull.mergedAt && (
                                <p>
                                    <strong>Merged:</strong>{" "}
                                    {formatDate(
                                        selectedPull.mergedAt
                                    )}
                                </p>
                            )}

                            <p>
                                <strong>Head SHA:</strong>{" "}
                                <code>
                                    {selectedPull.headSha ||
                                        "—"}
                                </code>
                            </p>

                            <p>
                                <strong>Base SHA:</strong>{" "}
                                <code>
                                    {selectedPull.baseSha ||
                                        "—"}
                                </code>
                            </p>

                            <h3>Description</h3>

                            <div
                                style={{
                                    whiteSpace: "pre-wrap",
                                    padding: "12px",
                                    background: "#f7f7f7",
                                    borderRadius: "6px"
                                }}
                            >
                                {selectedPull.description ||
                                    "No description."}
                            </div>

                            <div
                                style={{
                                    display: "flex",
                                    flexWrap: "wrap",
                                    gap: "8px",
                                    marginTop: "20px"
                                }}
                            >
                                <button
                                    type="button"
                                    onClick={() =>
                                        setShowUpdateForm(
                                            !showUpdateForm
                                        )
                                    }
                                >
                                    Edit PR
                                </button>

                                <button
                                    type="button"
                                    onClick={() => {
                                        setShowReviewForm(
                                            !showReviewForm
                                        );
                                        setReviewForm({
                                            commitId:
                                                selectedPull.headSha ||
                                                "",
                                            body: "",
                                            event: "COMMENT"
                                        });
                                    }}
                                >
                                    Add Review
                                </button>

                                {!selectedPull.mergedAt &&
                                    selectedPull.state !==
                                    "closed" && (
                                        <button
                                            type="button"
                                            onClick={() =>
                                                setShowMergeForm(
                                                    !showMergeForm
                                                )
                                            }
                                        >
                                            Merge PR
                                        </button>
                                    )}

                                {selectedPull.htmlUrl && (
                                    <a
                                        href={
                                            selectedPull.htmlUrl
                                        }
                                        target="_blank"
                                        rel="noreferrer"
                                    >
                                        Open on GitHub
                                    </a>
                                )}

                                <button
                                    type="button"
                                    onClick={closeDetails}
                                    disabled={actionLoading}
                                >
                                    Close Details
                                </button>
                            </div>

                            {showUpdateForm && (
                                <div
                                    style={{
                                        marginTop: "20px",
                                        padding: "16px",
                                        border:
                                            "1px solid #ddd",
                                        borderRadius: "8px"
                                    }}
                                >
                                    <h3>
                                        Update Pull Request
                                    </h3>

                                    <form
                                        onSubmit={
                                            updatePullRequest
                                        }
                                    >
                                        <input
                                            type="text"
                                            value={
                                                updateForm.title
                                            }
                                            placeholder="Title"
                                            onChange={(event) =>
                                                setUpdateForm({
                                                    ...updateForm,
                                                    title:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "10px"
                                            }}
                                        />

                                        <textarea
                                            value={
                                                updateForm.description
                                            }
                                            placeholder="Description"
                                            rows={5}
                                            onChange={(event) =>
                                                setUpdateForm({
                                                    ...updateForm,
                                                    description:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "10px"
                                            }}
                                        />

                                        <input
                                            type="text"
                                            value={
                                                updateForm.baseBranch
                                            }
                                            placeholder="Base branch"
                                            onChange={(event) =>
                                                setUpdateForm({
                                                    ...updateForm,
                                                    baseBranch:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "10px"
                                            }}
                                        />

                                        <select
                                            value={
                                                updateForm.state
                                            }
                                            onChange={(event) =>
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
                                                    "10px"
                                            }}
                                        >
                                            <option value="open">
                                                Open
                                            </option>
                                            <option value="closed">
                                                Closed
                                            </option>
                                        </select>

                                        <label
                                            style={{
                                                display: "block",
                                                marginBottom:
                                                    "16px"
                                            }}
                                        >
                                            <input
                                                type="checkbox"
                                                checked={
                                                    updateForm.draft
                                                }
                                                onChange={(
                                                    event
                                                ) =>
                                                    setUpdateForm({
                                                        ...updateForm,
                                                        draft:
                                                        event
                                                            .target
                                                            .checked
                                                    })
                                                }
                                            />
                                            {" "}Draft
                                        </label>

                                        <button
                                            type="submit"
                                            disabled={
                                                actionLoading
                                            }
                                        >
                                            {actionLoading
                                                ? "Updating..."
                                                : "Update"}
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                setShowUpdateForm(
                                                    false
                                                )
                                            }
                                            style={{
                                                marginLeft:
                                                    "8px"
                                            }}
                                        >
                                            Cancel
                                        </button>
                                    </form>
                                </div>
                            )}

                            {showMergeForm && (
                                <div
                                    style={{
                                        marginTop: "20px",
                                        padding: "16px",
                                        border:
                                            "1px solid #ddd",
                                        borderRadius: "8px"
                                    }}
                                >
                                    <h3>Merge Pull Request</h3>

                                    <form
                                        onSubmit={
                                            mergePullRequest
                                        }
                                    >
                                        <label>
                                            Merge Method
                                        </label>

                                        <select
                                            value={
                                                mergeForm.mergeMethod
                                            }
                                            onChange={(event) =>
                                                setMergeForm({
                                                    ...mergeForm,
                                                    mergeMethod:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                display: "block",
                                                marginTop:
                                                    "6px",
                                                marginBottom:
                                                    "12px"
                                            }}
                                        >
                                            <option value="merge">
                                                Merge
                                            </option>
                                            <option value="squash">
                                                Squash
                                            </option>
                                            <option value="rebase">
                                                Rebase
                                            </option>
                                        </select>

                                        <input
                                            type="text"
                                            placeholder="Commit title (optional)"
                                            value={
                                                mergeForm.commitTitle
                                            }
                                            onChange={(event) =>
                                                setMergeForm({
                                                    ...mergeForm,
                                                    commitTitle:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "10px"
                                            }}
                                        />

                                        <textarea
                                            placeholder="Commit message (optional)"
                                            value={
                                                mergeForm.commitMessage
                                            }
                                            onChange={(event) =>
                                                setMergeForm({
                                                    ...mergeForm,
                                                    commitMessage:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            rows={4}
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "12px"
                                            }}
                                        />

                                        <button
                                            type="submit"
                                            disabled={
                                                actionLoading
                                            }
                                        >
                                            {actionLoading
                                                ? "Merging..."
                                                : "Confirm Merge"}
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                setShowMergeForm(
                                                    false
                                                )
                                            }
                                            style={{
                                                marginLeft:
                                                    "8px"
                                            }}
                                        >
                                            Cancel
                                        </button>
                                    </form>
                                </div>
                            )}

                            {showReviewForm && (
                                <div
                                    style={{
                                        marginTop: "20px",
                                        padding: "16px",
                                        border:
                                            "1px solid #ddd",
                                        borderRadius: "8px"
                                    }}
                                >
                                    <h3>Submit Review</h3>

                                    <form
                                        onSubmit={submitReview}
                                    >
                                        <input
                                            type="text"
                                            placeholder="Commit ID"
                                            value={
                                                reviewForm.commitId
                                            }
                                            onChange={(event) =>
                                                setReviewForm({
                                                    ...reviewForm,
                                                    commitId:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "10px"
                                            }}
                                        />

                                        <select
                                            value={
                                                reviewForm.event
                                            }
                                            onChange={(event) =>
                                                setReviewForm({
                                                    ...reviewForm,
                                                    event:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                marginBottom:
                                                    "10px"
                                            }}
                                        >
                                            <option value="COMMENT">
                                                Comment
                                            </option>
                                            <option value="APPROVE">
                                                Approve
                                            </option>
                                            <option value="REQUEST_CHANGES">
                                                Request Changes
                                            </option>
                                        </select>

                                        <textarea
                                            placeholder="Review comment"
                                            value={
                                                reviewForm.body
                                            }
                                            onChange={(event) =>
                                                setReviewForm({
                                                    ...reviewForm,
                                                    body:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            rows={5}
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "12px"
                                            }}
                                        />

                                        <h4>
                                            Inline Comments
                                        </h4>

                                        {reviewComments.length >
                                            0 && (
                                                <div
                                                    style={{
                                                        marginBottom:
                                                            "12px"
                                                    }}
                                                >
                                                    {reviewComments.map(
                                                        (
                                                            comment,
                                                            index
                                                        ) => (
                                                            <div
                                                                key={
                                                                    index
                                                                }
                                                                style={{
                                                                    padding:
                                                                        "10px",
                                                                    marginBottom:
                                                                        "8px",
                                                                    border:
                                                                        "1px solid #ddd",
                                                                    borderRadius:
                                                                        "6px"
                                                                }}
                                                            >
                                                                <strong>
                                                                    {
                                                                        comment.path
                                                                    }
                                                                </strong>

                                                                <p>
                                                                    {
                                                                        comment.body
                                                                    }
                                                                </p>

                                                                <button
                                                                    type="button"
                                                                    onClick={() =>
                                                                        removeInlineComment(
                                                                            index
                                                                        )
                                                                    }
                                                                >
                                                                    Remove
                                                                </button>
                                                            </div>
                                                        )
                                                    )}
                                                </div>
                                            )}

                                        <input
                                            type="text"
                                            placeholder="File path"
                                            value={
                                                inlineComment.path
                                            }
                                            onChange={(event) =>
                                                setInlineComment({
                                                    ...inlineComment,
                                                    path:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "8px"
                                            }}
                                        />

                                        <textarea
                                            placeholder="Inline comment"
                                            value={
                                                inlineComment.body
                                            }
                                            onChange={(event) =>
                                                setInlineComment({
                                                    ...inlineComment,
                                                    body:
                                                    event
                                                        .target
                                                        .value
                                                })
                                            }
                                            rows={3}
                                            style={{
                                                width: "100%",
                                                marginBottom:
                                                    "8px"
                                            }}
                                        />

                                        <div
                                            style={{
                                                display: "grid",
                                                gridTemplateColumns:
                                                    "1fr 1fr",
                                                gap: "8px",
                                                marginBottom:
                                                    "8px"
                                            }}
                                        >
                                            <input
                                                type="number"
                                                placeholder="Position"
                                                value={
                                                    inlineComment.position
                                                }
                                                onChange={(
                                                    event
                                                ) =>
                                                    setInlineComment({
                                                        ...inlineComment,
                                                        position:
                                                        event
                                                            .target
                                                            .value
                                                    })
                                                }
                                            />

                                            <input
                                                type="number"
                                                placeholder="Line"
                                                value={
                                                    inlineComment.line
                                                }
                                                onChange={(
                                                    event
                                                ) =>
                                                    setInlineComment({
                                                        ...inlineComment,
                                                        line:
                                                        event
                                                            .target
                                                            .value
                                                    })
                                                }
                                            />
                                        </div>

                                        <button
                                            type="button"
                                            onClick={
                                                addInlineComment
                                            }
                                            style={{
                                                marginBottom:
                                                    "16px"
                                            }}
                                        >
                                            Add Inline Comment
                                        </button>

                                        <br />

                                        <button
                                            type="submit"
                                            disabled={
                                                actionLoading
                                            }
                                        >
                                            {actionLoading
                                                ? "Submitting..."
                                                : "Submit Review"}
                                        </button>

                                        <button
                                            type="button"
                                            onClick={() =>
                                                setShowReviewForm(
                                                    false
                                                )
                                            }
                                            style={{
                                                marginLeft:
                                                    "8px"
                                            }}
                                        >
                                            Cancel
                                        </button>
                                    </form>
                                </div>
                            )}

                            <hr
                                style={{
                                    margin:
                                        "28px 0"
                                }}
                            />

                            <section>
                                <h3>
                                    Changed Files (
                                    {filteredFiles.length})
                                </h3>

                                {filesLoading ? (
                                    <p>
                                        Loading changed
                                        files...
                                    </p>
                                ) : filteredFiles.length ===
                                0 ? (
                                    <p>
                                        No changed files found.
                                    </p>
                                ) : (
                                    <div
                                        style={{
                                            display:
                                                "grid",
                                            gap: "12px"
                                        }}
                                    >
                                        {filteredFiles.map(
                                            (file) => (
                                                <div
                                                    key={
                                                        file.sha ||
                                                        file.filename
                                                    }
                                                    style={{
                                                        border:
                                                            "1px solid #ddd",
                                                        borderRadius:
                                                            "8px",
                                                        padding:
                                                            "14px"
                                                    }}
                                                >
                                                    <div
                                                        style={{
                                                            display:
                                                                "flex",
                                                            justifyContent:
                                                                "space-between",
                                                            gap:
                                                                "10px"
                                                        }}
                                                    >
                                                        <strong>
                                                            {
                                                                file.filename
                                                            }
                                                        </strong>

                                                        <span>
                                                            {
                                                                file.status
                                                            }
                                                        </span>
                                                    </div>

                                                    <p
                                                        style={{
                                                            margin:
                                                                "8px 0"
                                                        }}
                                                    >
                                                        <span
                                                            style={{
                                                                marginRight:
                                                                    "12px"
                                                            }}
                                                        >
                                                            +{" "}
                                                            {
                                                                file.additions
                                                            }
                                                        </span>

                                                        <span
                                                            style={{
                                                                marginRight:
                                                                    "12px"
                                                            }}
                                                        >
                                                            -{" "}
                                                            {
                                                                file.deletions
                                                            }
                                                        </span>

                                                        <span>
                                                            Changes:{" "}
                                                            {
                                                                file.changes
                                                            }
                                                        </span>
                                                    </p>

                                                    {file.patch && (
                                                        <details>
                                                            <summary>
                                                                View patch
                                                            </summary>

                                                            <pre
                                                                style={{
                                                                    overflowX:
                                                                        "auto",
                                                                    padding:
                                                                        "12px",
                                                                    background:
                                                                        "#f5f5f5",
                                                                    marginTop:
                                                                        "10px"
                                                                }}
                                                            >
                                                                {
                                                                    file.patch
                                                                }
                                                            </pre>
                                                        </details>
                                                    )}

                                                    {file.blobUrl && (
                                                        <a
                                                            href={
                                                                file.blobUrl
                                                            }
                                                            target="_blank"
                                                            rel="noreferrer"
                                                        >
                                                            View on GitHub
                                                        </a>
                                                    )}
                                                </div>
                                            )
                                        )}
                                    </div>
                                )}
                            </section>

                            <hr
                                style={{
                                    margin:
                                        "28px 0"
                                }}
                            />

                            <section>
                                <h3>
                                    Reviews (
                                    {reviews.length})
                                </h3>

                                {reviewsLoading ? (
                                    <p>
                                        Loading reviews...
                                    </p>
                                ) : reviews.length === 0 ? (
                                    <p>
                                        No reviews found.
                                    </p>
                                ) : (
                                    <div
                                        style={{
                                            display:
                                                "grid",
                                            gap: "12px"
                                        }}
                                    >
                                        {reviews.map(
                                            (review) => (
                                                <div
                                                    key={
                                                        review.id
                                                    }
                                                    style={{
                                                        border:
                                                            "1px solid #ddd",
                                                        borderRadius:
                                                            "8px",
                                                        padding:
                                                            "14px"
                                                    }}
                                                >
                                                    <div
                                                        style={{
                                                            display:
                                                                "flex",
                                                            alignItems:
                                                                "center",
                                                            gap:
                                                                "10px"
                                                        }}
                                                    >
                                                        {review.authorAvatarUrl && (
                                                            <img
                                                                src={
                                                                    review.authorAvatarUrl
                                                                }
                                                                alt={
                                                                    review.authorLogin ||
                                                                    "Reviewer"
                                                                }
                                                                width="36"
                                                                height="36"
                                                                style={{
                                                                    borderRadius:
                                                                        "50%"
                                                                }}
                                                            />
                                                        )}

                                                        <strong>
                                                            {
                                                                review.authorLogin
                                                            }
                                                        </strong>

                                                        <span>
                                                            {
                                                                review.state
                                                            }
                                                        </span>
                                                    </div>

                                                    <p
                                                        style={{
                                                            whiteSpace:
                                                                "pre-wrap"
                                                        }}
                                                    >
                                                        {review.body ||
                                                            "No review comment."}
                                                    </p>

                                                    <small>
                                                        {
                                                            formatDate(
                                                                review.submittedAt
                                                            )
                                                        }
                                                    </small>

                                                    {review.commitId && (
                                                        <p>
                                                            Commit:{" "}
                                                            <code>
                                                                {
                                                                    review.commitId
                                                                }
                                                            </code>
                                                        </p>
                                                    )}

                                                    {review.htmlUrl && (
                                                        <a
                                                            href={
                                                                review.htmlUrl
                                                            }
                                                            target="_blank"
                                                            rel="noreferrer"
                                                        >
                                                            View Review
                                                        </a>
                                                    )}
                                                </div>
                                            )
                                        )}
                                    </div>
                                )}
                            </section>
                        </>
                    )}
                </div>
            )}
        </div>
    );
}

export default GitHubPullRequests;