import { useEffect, useState } from "react";
import { apiRequest } from "../api/api";

function GitHubExplorer({ projectId }) {
    const [branches, setBranches] = useState([]);
    const [selectedBranch, setSelectedBranch] = useState("");

    const [files, setFiles] = useState([]);
    const [currentPath, setCurrentPath] = useState("");

    const [selectedFile, setSelectedFile] = useState(null);
    const [fileContent, setFileContent] = useState("");

    const [commits, setCommits] = useState([]);

    const [loadingBranches, setLoadingBranches] = useState(false);
    const [loadingFiles, setLoadingFiles] = useState(false);
    const [loadingContent, setLoadingContent] = useState(false);
    const [loadingCommits, setLoadingCommits] = useState(false);

    const [error, setError] = useState("");

    // =========================
    // LOAD BRANCHES
    // =========================

    useEffect(() => {
        loadBranches();
        loadCommits();
    }, [projectId]);

    async function loadBranches() {
        try {
            setLoadingBranches(true);
            setError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/github/branches`
            );

            setBranches(Array.isArray(data) ? data : []);

            if (Array.isArray(data) && data.length > 0) {
                const defaultBranch =
                    data.find(
                        (branch) =>
                            branch.name === "main" ||
                            branch.name === "master"
                    ) || data[0];

                setSelectedBranch(
                    defaultBranch.name || ""
                );
            }
        } catch (err) {
            setError(
                err.message ||
                "Failed to load GitHub branches."
            );
        } finally {
            setLoadingBranches(false);
        }
    }

    // =========================
    // LOAD FILES
    // =========================

    async function loadFiles(path = "") {
        try {
            setLoadingFiles(true);
            setError("");

            const endpoint = path
                ? `/api/projects/${projectId}/github/files?path=${encodeURIComponent(path)}`
                : `/api/projects/${projectId}/github/files`;

            const data = await apiRequest(endpoint);

            setFiles(Array.isArray(data) ? data : []);
            setCurrentPath(path);
            setSelectedFile(null);
            setFileContent("");
        } catch (err) {
            setError(
                err.message ||
                "Failed to load repository files."
            );
        } finally {
            setLoadingFiles(false);
        }
    }

    // =========================
    // OPEN FILE
    // =========================

    async function openFile(file) {
        const path =
            file.path ||
            file.name ||
            "";

        const type =
            file.type ||
            file.fileType ||
            "";

        // GitHub usually returns "file" for files
        // and "dir" for folders.
        const isDirectory =
            type === "dir" ||
            type === "directory" ||
            file.directory === true;

        if (isDirectory) {
            await loadFiles(path);
            return;
        }

        try {
            setLoadingContent(true);
            setError("");

            const endpoint =
                `/api/projects/${projectId}/github/files/content?path=${encodeURIComponent(path)}`;

            const data = await apiRequest(endpoint);

            setSelectedFile(file);

            if (typeof data === "string") {
                setFileContent(data);
            } else {
                setFileContent(
                    data.content ||
                    data.decodedContent ||
                    data.fileContent ||
                    ""
                );
            }
        } catch (err) {
            setError(
                err.message ||
                "Failed to load file content."
            );
        } finally {
            setLoadingContent(false);
        }
    }

    // =========================
    // GO TO PARENT DIRECTORY
    // =========================

    async function goBack() {
        if (!currentPath) {
            return;
        }

        const parts = currentPath
            .split("/")
            .filter(Boolean);

        parts.pop();

        const parentPath = parts.join("/");

        await loadFiles(parentPath);
    }

    // =========================
    // LOAD COMMITS
    // =========================

    async function loadCommits() {
        try {
            setLoadingCommits(true);

            const data = await apiRequest(
                `/api/projects/${projectId}/github/commits`
            );

            setCommits(
                Array.isArray(data) ? data : []
            );
        } catch (err) {
            setError(
                err.message ||
                "Failed to load commits."
            );
        } finally {
            setLoadingCommits(false);
        }
    }

    return (
        <div
            style={{
                marginTop: "30px",
                padding: "24px",
                border: "1px solid #ddd",
                borderRadius: "12px",
                background: "#fff"
            }}
        >
            <h2
                style={{
                    textAlign: "center",
                    marginBottom: "10px"
                }}
            >
                Repository Explorer
            </h2>

            <p
                style={{
                    textAlign: "center",
                    color: "#666",
                    marginBottom: "25px"
                }}
            >
                Explore branches, files and commit history.
            </p>

            {error && (
                <div
                    style={{
                        padding: "12px",
                        marginBottom: "20px",
                        borderRadius: "8px",
                        background: "#ffecec",
                        color: "#b00020",
                        border: "1px solid #f5b5b5"
                    }}
                >
                    {error}
                </div>
            )}

            {/* =========================
                BRANCHES
            ========================= */}

            <div
                style={{
                    border: "1px solid #ddd",
                    borderRadius: "10px",
                    padding: "18px",
                    marginBottom: "20px"
                }}
            >
                <h3>Branches</h3>

                {loadingBranches ? (
                    <p>Loading branches...</p>
                ) : branches.length === 0 ? (
                    <p>No branches found.</p>
                ) : (
                    <select
                        value={selectedBranch}
                        onChange={(event) =>
                            setSelectedBranch(
                                event.target.value
                            )
                        }
                        style={{
                            padding: "10px",
                            minWidth: "250px"
                        }}
                    >
                        {branches.map((branch, index) => (
                            <option
                                key={
                                    branch.name ||
                                    branch.id ||
                                    index
                                }
                                value={branch.name || ""}
                            >
                                {branch.name}
                            </option>
                        ))}
                    </select>
                )}

                {selectedBranch && (
                    <p
                        style={{
                            marginTop: "10px",
                            color: "#555"
                        }}
                    >
                        Selected branch:{" "}
                        <strong>
                            {selectedBranch}
                        </strong>
                    </p>
                )}
            </div>

            {/* =========================
                FILE EXPLORER
            ========================= */}

            <div
                style={{
                    border: "1px solid #ddd",
                    borderRadius: "10px",
                    padding: "18px",
                    marginBottom: "20px"
                }}
            >
                <div
                    style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        marginBottom: "15px"
                    }}
                >
                    <h3 style={{ margin: 0 }}>
                        Files
                    </h3>

                    <div>
                        {currentPath && (
                            <button
                                onClick={goBack}
                                style={{
                                    marginRight: "8px",
                                    padding: "8px 12px",
                                    cursor: "pointer"
                                }}
                            >
                                ← Back
                            </button>
                        )}

                        <button
                            onClick={() =>
                                loadFiles(currentPath)
                            }
                            style={{
                                padding: "8px 12px",
                                cursor: "pointer"
                            }}
                        >
                            Refresh
                        </button>
                    </div>
                </div>

                <div
                    style={{
                        background: "#f5f5f5",
                        padding: "10px",
                        borderRadius: "6px",
                        marginBottom: "15px",
                        fontFamily: "monospace"
                    }}
                >
                    /{currentPath}
                </div>

                {!files.length && !loadingFiles && (
                    <button
                        onClick={() => loadFiles("")}
                        style={{
                            padding: "10px 16px",
                            cursor: "pointer"
                        }}
                    >
                        Load Repository Files
                    </button>
                )}

                {loadingFiles ? (
                    <p>Loading files...</p>
                ) : (
                    <div>
                        {files.map((file, index) => {
                            const path =
                                file.path ||
                                file.name ||
                                "";

                            const type =
                                file.type ||
                                file.fileType ||
                                "";

                            const isDirectory =
                                type === "dir" ||
                                type === "directory" ||
                                file.directory === true;

                            return (
                                <div
                                    key={
                                        file.sha ||
                                        file.id ||
                                        path ||
                                        index
                                    }
                                    onClick={() =>
                                        openFile(file)
                                    }
                                    style={{
                                        display: "flex",
                                        alignItems: "center",
                                        gap: "10px",
                                        padding: "12px",
                                        borderBottom:
                                            "1px solid #eee",
                                        cursor: "pointer"
                                    }}
                                >
                                    <span
                                        style={{
                                            fontSize: "20px"
                                        }}
                                    >
                                        {isDirectory
                                            ? "📁"
                                            : "📄"}
                                    </span>

                                    <span>
                                        {file.name ||
                                            path}
                                    </span>
                                </div>
                            );
                        })}
                    </div>
                )}
            </div>

            {/* =========================
                FILE CONTENT
            ========================= */}

            {selectedFile && (
                <div
                    style={{
                        border: "1px solid #ddd",
                        borderRadius: "10px",
                        padding: "18px",
                        marginBottom: "20px"
                    }}
                >
                    <h3>
                        {selectedFile.name ||
                            selectedFile.path}
                    </h3>

                    {loadingContent ? (
                        <p>
                            Loading file content...
                        </p>
                    ) : (
                        <pre
                            style={{
                                background: "#1e1e1e",
                                color: "#f5f5f5",
                                padding: "18px",
                                borderRadius: "8px",
                                overflowX: "auto",
                                maxHeight: "600px",
                                overflowY: "auto",
                                textAlign: "left",
                                whiteSpace: "pre-wrap"
                            }}
                        >
                            {fileContent}
                        </pre>
                    )}
                </div>
            )}

            {/* =========================
                COMMITS
            ========================= */}

            <div
                style={{
                    border: "1px solid #ddd",
                    borderRadius: "10px",
                    padding: "18px"
                }}
            >
                <div
                    style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center"
                    }}
                >
                    <h3>Commit History</h3>

                    <button
                        onClick={loadCommits}
                        style={{
                            padding: "8px 12px",
                            cursor: "pointer"
                        }}
                    >
                        Refresh
                    </button>
                </div>

                {loadingCommits ? (
                    <p>Loading commits...</p>
                ) : commits.length === 0 ? (
                    <p>No commits found.</p>
                ) : (
                    <div>
                        {commits.map(
                            (commit, index) => (
                                <div
                                    key={
                                        commit.sha ||
                                        commit.id ||
                                        index
                                    }
                                    style={{
                                        padding: "14px 0",
                                        borderBottom:
                                            "1px solid #eee"
                                    }}
                                >
                                    <strong>
                                        {commit.message ||
                                            commit.commitMessage ||
                                            "Commit"}
                                    </strong>

                                    <div
                                        style={{
                                            marginTop: "6px",
                                            color: "#666"
                                        }}
                                    >
                                        {commit.authorName ||
                                            commit.author ||
                                            commit.login ||
                                            "Unknown author"}
                                    </div>

                                    <div
                                        style={{
                                            marginTop: "4px",
                                            fontSize: "13px",
                                            color: "#888"
                                        }}
                                    >
                                        {commit.sha
                                            ? commit.sha.substring(
                                                0,
                                                8
                                            )
                                            : ""}
                                    </div>
                                </div>
                            )
                        )}
                    </div>
                )}
            </div>
        </div>
    );
}

export default GitHubExplorer;