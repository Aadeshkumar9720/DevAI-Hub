import { useEffect, useMemo, useState } from "react";
import { apiRequest } from "../api/api";
import GitHubExplorer from "./GitHubExplorer";
import GitHubPullRequests from "./GitHubPullRequests";
import GitHubIssues from "./GitHubIssues";
import {
    useQueryNavigation,
    readTextParam
} from "../routes/queryParams";

function GitHub({ projectId }) {
    const { params, updateParams } = useQueryNavigation();

    const requestedBranch = readTextParam(
        params,
        "branch",
        "",
        255
    );

    const requestedPath = readTextParam(
        params,
        "path",
        "",
        2048
    );

    const requestedFile = readTextParam(
        params,
        "file",
        "",
        2048
    );
    // =========================================================
    // CONNECTION
    // =========================================================

    const [connection, setConnection] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    // =========================================================
    // REPOSITORIES
    // =========================================================

    const [repositories, setRepositories] = useState([]);
    const [loadingRepositories, setLoadingRepositories] =
        useState(false);
    const [repositoryError, setRepositoryError] =
        useState("");
    const [searchTerm, setSearchTerm] = useState("");

    // =========================================================
    // LINKED REPOSITORY
    // =========================================================

    const [linkedRepository, setLinkedRepository] =
        useState(null);

    const [loadingLinkedRepository, setLoadingLinkedRepository] =
        useState(false);

    const [linkingRepositoryId, setLinkingRepositoryId] =
        useState(null);

    const [unlinking, setUnlinking] = useState(false);
    const [linkError, setLinkError] = useState("");

    // =========================================================
    // REPOSITORY EXPLORER
    // =========================================================

    const [branches, setBranches] = useState([]);
    const getBranchName = branch =>
        branch.name ??
        branch.branchName ??
        branch.ref ??
        "";

    const selectedBranch = branches.some(
        branch => getBranchName(branch) === requestedBranch
    )
        ? requestedBranch
        : branches.length > 0
            ? getBranchName(branches[0])
            : "";

    const [loadingBranches, setLoadingBranches] =
        useState(false);

    const [branchError, setBranchError] = useState("");

    const [files, setFiles] = useState([]);
    const [currentPath, setCurrentPath] = useState("");

    const [loadingFiles, setLoadingFiles] = useState(false);
    const [fileError, setFileError] = useState("");

    // =========================================================
    // FILE CONTENT
    // =========================================================

    const [selectedFile, setSelectedFile] = useState(null);
    const [fileContent, setFileContent] = useState(null);

    const [loadingFileContent, setLoadingFileContent] =
        useState(false);

    const [fileContentError, setFileContentError] =
        useState("");

    // =========================================================
    // COMMITS
    // =========================================================

    const [commits, setCommits] = useState([]);
    const [loadingCommits, setLoadingCommits] =
        useState(false);
    const [commitError, setCommitError] = useState("");

    // =========================================================
    // LOAD CONNECTION
    // =========================================================
    const handleDisconnectGitHub = async () => {
        const confirmed = window.confirm(
            "Are you sure you want to disconnect GitHub?"
        );

        if (!confirmed) {
            return;
        }

        try {
            setLoading(true);
            setError("");

            await apiRequest(
                "/api/github/connection",
                {
                    method: "DELETE"
                }
            );

            setConnection({
                connected: false
            });

            setRepositories([]);
            setLinkedRepository(null);
            setBranches([]);
            setFiles([]);
            setCommits([]);
            setCurrentPath("");
            setSelectedFile(null);
            setFileContent(null);
            updateParams(
                {
                    branch: null,
                    path: null,
                    file: null,
                    issue: null,
                    issueState: null,
                    pr: null,
                    prState: null
                },
                {
                    replace: true
                }
            );
        } catch (err) {
            console.error(
                "Failed to disconnect GitHub:",
                err
            );

            setError(
                err.message ||
                "Failed to disconnect GitHub."
            );
        } finally {
            setLoading(false);
        }
    };


    const loadConnection = async () => {
        try {
            setLoading(true);
            setError("");

            const data = await apiRequest(
                "/api/github/connection"
            );

            setConnection(data);
        } catch (err) {
            console.error(
                "Failed to load GitHub connection:",
                err
            );

            setError(
                err.message ||
                "Failed to load GitHub connection."
            );
        } finally {
            setLoading(false);
        }
    };
    const handleConnectGitHub = async () => {
        try {
            setLoading(true);
            setError("");

            const authorizationUrl = await apiRequest(
                "/api/github/connect-url"
            );

            if (!authorizationUrl) {
                throw new Error(
                    "GitHub authorization URL was not returned."
                );
            }

            window.location.href = authorizationUrl;

        } catch (err) {
            console.error(
                "Failed to start GitHub connection:",
                err
            );

            setError(
                err.message ||
                "Failed to start GitHub connection."
            );

            setLoading(false);
        }
    };
    // =========================================================
    // LOAD REPOSITORIES
    // =========================================================

    const loadRepositories = async () => {
        try {
            setLoadingRepositories(true);
            setRepositoryError("");

            const data = await apiRequest(
                "/api/github/repositories"
            );

            setRepositories(
                Array.isArray(data) ? data : []
            );
        } catch (err) {
            console.error(
                "Failed to load GitHub repositories:",
                err
            );

            setRepositoryError(
                err.message ||
                "Failed to load GitHub repositories."
            );
        } finally {
            setLoadingRepositories(false);
        }
    };

    // =========================================================
    // LOAD LINKED REPOSITORY
    // =========================================================

    const loadLinkedRepository = async () => {
        try {
            setLoadingLinkedRepository(true);
            setLinkError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/github/repository`
            );

            setLinkedRepository(data);
        } catch (err) {
            /*
             * No linked repository is a valid state.
             */

            console.log(
                "No linked GitHub repository:",
                err.message
            );

            setLinkedRepository(null);
        } finally {
            setLoadingLinkedRepository(false);
        }
    };

    // =========================================================
    // LOAD BRANCHES
    // =========================================================

    const loadBranches = async () => {
        try {
            setLoadingBranches(true);
            setBranchError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/github/branches`
            );

            setBranches(
                Array.isArray(data) ? data : []
            );

        } catch (err) {

            setBranches([]);

            setBranchError(
                err.message ||
                "Failed to load GitHub branches."
            );

        } finally {
            setLoadingBranches(false);
        }
    };

    // =========================================================
    // LOAD FILES
    // =========================================================

    // =========================================================
    // LOAD FILE CONTENT
    // =========================================================

    // =========================================================
    // LOAD COMMITS
    // =========================================================

    const loadCommits = async () => {
        try {
            setLoadingCommits(true);
            setCommitError("");

            const data = await apiRequest(
                `/api/projects/${projectId}/github/commits`
            );

            setCommits(
                Array.isArray(data) ? data : []
            );
        } catch (err) {
            console.error(
                "Failed to load GitHub commits:",
                err
            );

            setCommitError(
                err.message ||
                "Failed to load commit history."
            );

            setCommits([]);
        } finally {
            setLoadingCommits(false);
        }
    };
    const isValidRepositoryPath = path => {

        if (path === "") {
            return true;
        }

        if (
            path.length > 2048 ||
            path.startsWith("/") ||
            path.includes("\\") ||
            /[\u0000-\u001F\u007F]/.test(path)
        ) {
            return false;
        }

        return path.split("/").every(
            segment =>
                segment !== "" &&
                segment !== "." &&
                segment !== ".."
        );
    };

    // =========================================================
    // INITIAL CONNECTION
    // =========================================================

    useEffect(() => {
        loadConnection();
    }, []);

    // =========================================================
    // LOAD DATA AFTER GITHUB CONNECTION
    // =========================================================

    useEffect(() => {
        if (connection?.connected) {
            loadRepositories();
            loadLinkedRepository();
        }
    }, [connection?.connected, projectId]);

    // =========================================================
    // LOAD EXPLORER AFTER REPOSITORY IS LINKED
    // =========================================================

    useEffect(() => {

        if (connection?.connected && linkedRepository) {

            loadBranches();
            loadCommits();

        } else {

            setBranches([]);
            setCommits([]);

        }

    }, [connection?.connected, linkedRepository, projectId]);

    const [explorerReloadKey, setExplorerReloadKey] =
        useState(0);

    useEffect(() => {

        const controller = new AbortController();

        let active = true;

        setFiles([]);
        setSelectedFile(null);
        setFileContent(null);
        setFileError("");
        setFileContentError("");
        setLoadingFiles(false);
        setLoadingFileContent(false);
        setCurrentPath("");

        if (!connection?.connected || !linkedRepository) {
            return () => {
                active = false;
                controller.abort();
            };
        }

        const restoreExplorer = async () => {

            if (
                !isValidRepositoryPath(requestedPath) ||
                !isValidRepositoryPath(requestedFile)
            ) {
                setFileError("Invalid repository path.");
                return;
            }

            try {

                setLoadingFiles(true);
                setCurrentPath(requestedPath);

                const base =
                    `/api/projects/${projectId}/github/files`;

                const endpoint = requestedPath
                    ? `${base}?path=${encodeURIComponent(
                        requestedPath
                    )}`
                    : base;

                const data = await apiRequest(
                    endpoint,
                    {
                        signal: controller.signal
                    }
                );

                if (!active) {
                    return;
                }

                const fileList =
                    Array.isArray(data) ? data : [];

                setFiles(fileList);
                setLoadingFiles(false);

                if (!requestedFile) {
                    return;
                }

                const file = fileList.find(
                    item =>
                        getFilePath(item) === requestedFile &&
                        !isDirectory(item)
                );

                if (!file) {

                    setFileContentError(
                        "The requested file is unavailable."
                    );

                    return;
                }

                setSelectedFile(file);
                setLoadingFileContent(true);

                try {

                    const content = await apiRequest(
                        `${base}/content?path=${encodeURIComponent(
                            requestedFile
                        )}`,
                        {
                            signal: controller.signal
                        }
                    );

                    if (active) {
                        setFileContent(content);
                    }

                } catch (err) {

                    if (active) {
                        setFileContentError(
                            err.message ||
                            "Failed to load file content."
                        );
                    }

                } finally {

                    if (active) {
                        setLoadingFileContent(false);
                    }

                }

            } catch (err) {

                if (active) {

                    setFileError(
                        err.message ||
                        "Failed to load repository files."
                    );

                    setFiles([]);

                }

            } finally {

                if (active) {
                    setLoadingFiles(false);
                }

            }
        };

        restoreExplorer();

        return () => {

            active = false;
            controller.abort();

        };

    }, [
        projectId,
        connection?.connected,
        linkedRepository,
        requestedPath,
        requestedFile,
        explorerReloadKey
    ]);

    // =========================================================
    // FILTER REPOSITORIES
    // =========================================================

    const filteredRepositories = useMemo(() => {
        const search =
            searchTerm.trim().toLowerCase();

        if (!search) {
            return repositories;
        }

        return repositories.filter(
            (repository) => {
                const name =
                    repository.name?.toLowerCase() ||
                    "";

                const fullName =
                    repository.fullName?.toLowerCase() ||
                    "";

                const description =
                    repository.description?.toLowerCase() ||
                    "";

                const language =
                    repository.language?.toLowerCase() ||
                    "";

                return (
                    name.includes(search) ||
                    fullName.includes(search) ||
                    description.includes(search) ||
                    language.includes(search)
                );
            }
        );
    }, [repositories, searchTerm]);

    // =========================================================
    // LINKED REPOSITORY HELPERS
    // =========================================================

    const getLinkedRepositoryId = () => {
        if (!linkedRepository) {
            return null;
        }

        return (
            linkedRepository.githubRepositoryId ??
            linkedRepository.repositoryId ??
            linkedRepository.id ??
            null
        );
    };

    const getLinkedRepositoryName = () => {
        if (!linkedRepository) {
            return "";
        }

        return (
            linkedRepository.githubFullName ??
            linkedRepository.fullName ??
            linkedRepository.repositoryFullName ??
            ""
        );
    };

    // =========================================================
    // LINK REPOSITORY
    // =========================================================

    const handleLinkRepository = async (
        repository
    ) => {
        try {
            setLinkingRepositoryId(
                repository.id
            );

            setLinkError("");

            const requestBody = {
                githubRepositoryId:
                repository.id,

                githubFullName:
                repository.fullName
            };

            const data = await apiRequest(
                `/api/projects/${projectId}/github/repository`,
                {
                    method: "POST",
                    body: JSON.stringify(
                        requestBody
                    )
                }
            );

            updateParams(
                {
                    branch: null,
                    path: null,
                    file: null,
                    issue: null,
                    issueState: null,
                    pr: null,
                    prState: null
                },
                {
                    replace: true
                }
            );

            setLinkedRepository(data);

            await loadLinkedRepository();
        } catch (err) {
            console.error(
                "Failed to link GitHub repository:",
                err
            );

            setLinkError(
                err.message ||
                "Failed to link GitHub repository."
            );
        } finally {
            setLinkingRepositoryId(null);
        }
    };

    // =========================================================
    // UNLINK REPOSITORY
    // =========================================================

    const handleUnlinkRepository = async () => {
        const confirmed =
            window.confirm(
                "Are you sure you want to unlink the GitHub repository from this project?"
            );

        if (!confirmed) {
            return;
        }

        try {
            setUnlinking(true);
            setLinkError("");

            await apiRequest(
                `/api/projects/${projectId}/github/repository`,
                {
                    method: "DELETE"
                }
            );

            setLinkedRepository(null);
            updateParams(
                {
                    branch: null,
                    path: null,
                    file: null,
                    issue: null,
                    issueState: null,
                    pr: null,
                    prState: null

                },
                {
                    replace: true
                }
            );
        } catch (err) {
            console.error(
                "Failed to unlink GitHub repository:",
                err
            );

            setLinkError(
                err.message ||
                "Failed to unlink GitHub repository."
            );
        } finally {
            setUnlinking(false);
        }
    };

    // =========================================================
    // FILE / FOLDER HELPERS
    // =========================================================

    const isDirectory = (file) => {
        const type =
            file.type ??
            file.fileType ??
            "";

        return (
            type.toLowerCase() ===
            "dir" ||
            type.toLowerCase() ===
            "directory" ||
            type.toLowerCase() ===
            "folder"
        );
    };

    const getFileName = (file) => {
        return (
            file.name ??
            file.path ??
            file.filePath ??
            "Unknown"
        );
    };

    const getFilePath = (file) => {
        return (
            file.path ??
            file.filePath ??
            file.name ??
            ""
        );
    };

    const openDirectory = file => {

        const path = getFilePath(file);

        if (!path) {
            return;
        }

        updateParams({
            path: path,
            file: null
        });
    };

    const goToRoot = () => {

        updateParams({
            path: null,
            file: null
        });
    };

    const openRepositoryFile = file => {

        const path = getFilePath(file);

        if (!path) {
            return;
        }

        updateParams({
            file: path
        });
    };

    // =========================================================
    // FILE CONTENT HELPERS
    // =========================================================

    const getContentText = () => {
        if (!fileContent) {
            return "";
        }

        return (
            fileContent.content ??
            fileContent.fileContent ??
            fileContent.decodedContent ??
            ""
        );
    };

    // =========================================================
    // COMMIT HELPERS
    // =========================================================

    const getCommitMessage = (commit) => {
        return (
            commit.message ??
            commit.commitMessage ??
            commit.title ??
            "No commit message"
        );
    };

    const getCommitSha = (commit) => {
        return (
            commit.sha ??
            commit.commitSha ??
            commit.id ??
            ""
        );
    };

    const getCommitAuthor = (commit) => {
        return (
            commit.authorName ??
            commit.authorLogin ??
            commit.author ??
            "Unknown author"
        );
    };

    // =========================================================
    // LOADING CONNECTION
    // =========================================================

    if (loading) {
        return (
            <div
                style={{
                    padding: "24px",
                    textAlign: "center"
                }}
            >
                <h2>GitHub Integration</h2>
                <p>
                    Checking GitHub connection...
                </p>
            </div>
        );
    }

    // =========================================================
    // MAIN UI
    // =========================================================

    return (
        <div
            style={{
                maxWidth: "1100px",
                margin: "0 auto"
            }}
        >
            {/* =================================================
                HEADER
            ================================================= */}

            <div
                style={{
                    padding: "24px",
                    border: "1px solid #ccc",
                    borderRadius: "8px",
                    backgroundColor: "#fff",
                    marginBottom: "24px"
                }}
            >
                <h2
                    style={{
                        marginTop: 0
                    }}
                >
                    GitHub Integration
                </h2>

                <p
                    style={{
                        color: "#666"
                    }}
                >
                    Project ID: {projectId}
                </p>
            </div>

            {/* =================================================
                ERROR
            ================================================= */}

            {error && (
                <div
                    style={{
                        padding: "12px",
                        marginBottom: "20px",
                        border:
                            "1px solid #dc3545",
                        borderRadius: "6px",
                        color: "#b02a37",
                        backgroundColor:
                            "#fff5f5"
                    }}
                >
                    {error}
                </div>
            )}

            {/* =================================================
                CONNECTION
            ================================================= */}

            <div
                style={{
                    padding: "24px",
                    border:
                        "1px solid #ddd",
                    borderRadius: "8px",
                    backgroundColor: "#fff",
                    marginBottom: "24px"
                }}
            >
                <h3>
                    GitHub Connection
                </h3>

                {connection?.connected ? (
                    <div>
                        <p
                            style={{
                                color: "green",
                                fontWeight: "bold"
                            }}
                        >
                            ● GitHub Connected
                        </p>

                        {connection.githubLogin && (
                            <p>
                                Connected as{" "}
                                <strong>
                                    {connection.githubLogin}
                                </strong>
                            </p>
                        )}

                        <button
                            onClick={handleDisconnectGitHub}
                            disabled={loading}
                            style={{
                                marginTop: "12px",
                                padding: "9px 16px",
                                cursor: loading
                                    ? "not-allowed"
                                    : "pointer"
                            }}
                        >
                            {loading
                                ? "Disconnecting..."
                                : "Disconnect GitHub"}
                        </button>
                    </div>
                ) : (
                    <div>
                        <p>
                            GitHub is not connected.
                        </p>

                        <button
                            onClick={handleConnectGitHub}
                            disabled={loading}
                            style={{
                                marginTop: "12px",
                                padding: "10px 18px",
                                cursor: loading
                                    ? "not-allowed"
                                    : "pointer",
                                fontWeight: "bold"
                            }}
                        >
                            {loading
                                ? "Connecting..."
                                : "Connect GitHub"}
                        </button>
                    </div>
                )}
            </div>

            {connection?.connected && (
                <>
                    {/* =================================================
                        LINKED REPOSITORY
                    ================================================= */}

                    <div
                        style={{
                            padding: "24px",
                            border:
                                "1px solid #ddd",
                            borderRadius:
                                "8px",
                            backgroundColor:
                                "#fff",
                            marginBottom:
                                "24px"
                        }}
                    >
                        <h3>
                            Linked Repository
                        </h3>

                        {loadingLinkedRepository ? (
                            <p>
                                Checking linked
                                repository...
                            </p>
                        ) : linkedRepository ? (
                            <>
                                <p
                                    style={{
                                        fontSize:
                                            "18px",
                                        fontWeight:
                                            "bold"
                                    }}
                                >
                                    {
                                        getLinkedRepositoryName()
                                    }
                                </p>

                                <p
                                    style={{
                                        color:
                                            "green",
                                        fontWeight:
                                            "bold"
                                    }}
                                >
                                    ● Linked to this
                                    project
                                </p>

                                <button
                                    onClick={
                                        handleUnlinkRepository
                                    }
                                    disabled={
                                        unlinking
                                    }
                                    style={{
                                        padding:
                                            "9px 16px"
                                    }}
                                >
                                    {unlinking
                                        ? "Unlinking..."
                                        : "Unlink Repository"}
                                </button>
                            </>
                        ) : (
                            <p
                                style={{
                                    color:
                                        "#666"
                                }}
                            >
                                No GitHub
                                repository is
                                linked to this
                                project.
                            </p>
                        )}

                        {linkError && (
                            <p
                                style={{
                                    color:
                                        "#b02a37",
                                    marginTop:
                                        "12px"
                                }}
                            >
                                {linkError}
                            </p>
                        )}
                    </div>

                    {/* =================================================
                        REPOSITORY LIST
                    ================================================= */}

                    <div
                        style={{
                            padding: "24px",
                            border:
                                "1px solid #ddd",
                            borderRadius:
                                "8px",
                            backgroundColor:
                                "#fff",
                            marginBottom:
                                "24px"
                        }}
                    >
                        <div
                            style={{
                                display:
                                    "flex",
                                justifyContent:
                                    "space-between",
                                alignItems:
                                    "center",
                                gap: "12px",
                                marginBottom:
                                    "20px",
                                flexWrap:
                                    "wrap"
                            }}
                        >
                            <h3
                                style={{
                                    margin: 0
                                }}
                            >
                                GitHub Repositories
                            </h3>

                            <button
                                onClick={
                                    loadRepositories
                                }
                                disabled={
                                    loadingRepositories
                                }
                            >
                                {loadingRepositories
                                    ? "Refreshing..."
                                    : "Refresh"}
                            </button>
                        </div>

                        <input
                            type="text"
                            placeholder="Search repositories..."
                            value={searchTerm}
                            onChange={(event) =>
                                setSearchTerm(
                                    event.target
                                        .value
                                )
                            }
                            style={{
                                width:
                                    "100%",
                                boxSizing:
                                    "border-box",
                                padding:
                                    "12px",
                                marginBottom:
                                    "20px"
                            }}
                        />

                        {repositoryError && (
                            <p
                                style={{
                                    color:
                                        "#b02a37"
                                }}
                            >
                                {
                                    repositoryError
                                }
                            </p>
                        )}

                        <div
                            style={{
                                display:
                                    "grid",
                                gridTemplateColumns:
                                    "repeat(auto-fit, minmax(300px, 1fr))",
                                gap: "16px"
                            }}
                        >
                            {filteredRepositories.map(
                                (repository) => {
                                    const isLinked =
                                        getLinkedRepositoryId() ===
                                        repository.id;

                                    const isLinking =
                                        linkingRepositoryId ===
                                        repository.id;

                                    return (
                                        <div
                                            key={
                                                repository.id
                                            }
                                            style={{
                                                border:
                                                    "1px solid #ddd",
                                                borderRadius:
                                                    "8px",
                                                padding:
                                                    "20px",
                                                backgroundColor:
                                                    isLinked
                                                        ? "#f5fff5"
                                                        : "#fff"
                                            }}
                                        >
                                            <h4>
                                                {
                                                    repository.name
                                                }
                                            </h4>

                                            <p>
                                                {
                                                    repository.fullName
                                                }
                                            </p>

                                            <p
                                                style={{
                                                    color:
                                                        "#666"
                                                }}
                                            >
                                                {repository.description ||
                                                    "No description provided."}
                                            </p>

                                            <p>
                                                Language:{" "}
                                                {
                                                    repository.language
                                                }
                                            </p>

                                            <p>
                                                Branch:{" "}
                                                {
                                                    repository.defaultBranch
                                                }
                                            </p>

                                            <a
                                                href={
                                                    repository.htmlUrl
                                                }
                                                target="_blank"
                                                rel="noreferrer"
                                            >
                                                Open GitHub
                                            </a>

                                            {" "}

                                            <button
                                                onClick={() =>
                                                    handleLinkRepository(
                                                        repository
                                                    )
                                                }
                                                disabled={
                                                    isLinked ||
                                                    isLinking ||
                                                    linkingRepositoryId !==
                                                    null
                                                }
                                            >
                                                {isLinked
                                                    ? "Linked"
                                                    : isLinking
                                                        ? "Linking..."
                                                        : "Link to Project"}
                                            </button>
                                        </div>
                                    );
                                }
                            )}
                        </div>
                    </div>

                    {/* =================================================
                        REPOSITORY EXPLORER
                    ================================================= */}

                    {linkedRepository && (
                        <div
                            style={{
                                padding: "24px",
                                border:
                                    "1px solid #ddd",
                                borderRadius:
                                    "8px",
                                backgroundColor:
                                    "#fff",
                                marginBottom:
                                    "24px"
                            }}
                        >
                            <h2
                                style={{
                                    marginTop:
                                        0
                                }}
                            >
                                Repository Explorer
                            </h2>

                            <p
                                style={{
                                    color:
                                        "#666"
                                }}
                            >
                                {
                                    getLinkedRepositoryName()
                                }
                            </p>

                            {/* =================================================
                                BRANCH SELECTOR
                            ================================================= */}

                            <div
                                style={{
                                    marginBottom:
                                        "24px"
                                }}
                            >
                                <label
                                    style={{
                                        fontWeight:
                                            "bold",
                                        marginRight:
                                            "10px"
                                    }}
                                >
                                    Branch:
                                </label>

                                {loadingBranches ? (
                                    <span>
                                        Loading
                                        branches...
                                    </span>
                                ) : (
                                    <select
                                        value={
                                            selectedBranch
                                        }
                                        onChange={event =>
                                            updateParams({
                                                branch: event.target.value
                                            })
                                        }
                                    >
                                        {branches.length ===
                                        0 ? (
                                            <option value="">
                                                No branches
                                                found
                                            </option>
                                        ) : (
                                            branches.map(
                                                (
                                                    branch,
                                                    index
                                                ) => {
                                                    const name =
                                                        branch.name ??
                                                        branch.branchName ??
                                                        branch.ref ??
                                                        `Branch ${index + 1}`;

                                                    return (
                                                        <option
                                                            key={
                                                                name
                                                            }
                                                            value={
                                                                name
                                                            }
                                                        >
                                                            {
                                                                name
                                                            }
                                                        </option>
                                                    );
                                                }
                                            )
                                        )}
                                    </select>
                                )}

                                {branchError && (
                                    <p
                                        style={{
                                            color:
                                                "#b02a37"
                                        }}
                                    >
                                        {
                                            branchError
                                        }
                                    </p>
                                )}

                                <p
                                    style={{
                                        color:
                                            "#777",
                                        fontSize:
                                            "13px"
                                    }}
                                >
                                    The current
                                    backend file
                                    and commit
                                    endpoints use
                                    the linked
                                    repository
                                    configuration
                                    and do not
                                    currently
                                    accept a
                                    branch
                                    parameter.
                                </p>
                            </div>

                            {/* =================================================
                                EXPLORER LAYOUT
                            ================================================= */}

                            <div
                                style={{
                                    display:
                                        "grid",
                                    gridTemplateColumns:
                                        "minmax(300px, 1fr) minmax(400px, 2fr)",
                                    gap:
                                        "20px",
                                    alignItems:
                                        "start"
                                }}
                            >
                                {/* =============================================
                                    FILE TREE
                                ============================================= */}

                                <div
                                    style={{
                                        border:
                                            "1px solid #ddd",
                                        borderRadius:
                                            "8px",
                                        padding:
                                            "16px",
                                        minHeight:
                                            "400px"
                                    }}
                                >
                                    <div
                                        style={{
                                            display:
                                                "flex",
                                            justifyContent:
                                                "space-between",
                                            alignItems:
                                                "center",
                                            marginBottom:
                                                "15px"
                                        }}
                                    >
                                        <h3
                                            style={{
                                                margin:
                                                    0
                                            }}
                                        >
                                            Files
                                        </h3>

                                        <button
                                            onClick={() =>
                                                setExplorerReloadKey(key => key + 1)
                                            }
                                            disabled={
                                                loadingFiles
                                            }
                                        >
                                            Refresh
                                        </button>
                                    </div>

                                    {currentPath && (
                                        <button
                                            onClick={
                                                goToRoot
                                            }
                                            style={{
                                                marginBottom:
                                                    "12px"
                                            }}
                                        >
                                            ← Root
                                        </button>
                                    )}

                                    <p
                                        style={{
                                            fontSize:
                                                "13px",
                                            color:
                                                "#777"
                                        }}
                                    >
                                        Path:{" "}
                                        {currentPath ||
                                            "/"}
                                    </p>

                                    {fileError && (
                                        <p
                                            style={{
                                                color:
                                                    "#b02a37"
                                            }}
                                        >
                                            {
                                                fileError
                                            }
                                        </p>
                                    )}
                                    {fileContentError && !selectedFile && (
                                        <p style={{ color: "#b02a37" }}>
                                            {fileContentError}
                                        </p>
                                    )}
                                    {loadingFiles ? (
                                        <p>
                                            Loading
                                            files...
                                        </p>
                                    ) : files.length ===
                                    0 ? (
                                        <p
                                            style={{
                                                color:
                                                    "#777"
                                            }}
                                        >
                                            No files
                                            found.
                                        </p>
                                    ) : (
                                        <div>
                                            {files.map(
                                                (
                                                    file,
                                                    index
                                                ) => {
                                                    const directory =
                                                        isDirectory(
                                                            file
                                                        );

                                                    const name =
                                                        getFileName(
                                                            file
                                                        );

                                                    return (
                                                        <button
                                                            key={`${getFilePath(
                                                                file
                                                            )}-${index}`}
                                                            onClick={() =>
                                                                directory
                                                                    ? openDirectory(file)
                                                                    : openRepositoryFile(file)
                                                            }
                                                            style={{
                                                                display:
                                                                    "block",
                                                                width:
                                                                    "100%",
                                                                textAlign:
                                                                    "left",
                                                                border:
                                                                    "none",
                                                                background:
                                                                    "transparent",
                                                                padding:
                                                                    "10px",
                                                                cursor:
                                                                    "pointer",
                                                                borderBottom:
                                                                    "1px solid #eee"
                                                            }}
                                                        >
                                                            {directory
                                                                ? "📁 "
                                                                : "📄 "}
                                                            {
                                                                name
                                                            }
                                                        </button>
                                                    );
                                                }
                                            )}
                                        </div>
                                    )}
                                </div>

                                {/* =============================================
                                    FILE CONTENT
                                ============================================= */}

                                <div
                                    style={{
                                        border:
                                            "1px solid #ddd",
                                        borderRadius:
                                            "8px",
                                        padding:
                                            "16px",
                                        minHeight:
                                            "400px"
                                    }}
                                >
                                    <h3
                                        style={{
                                            marginTop:
                                                0
                                        }}
                                    >
                                        File Contents
                                    </h3>

                                    {!selectedFile && (
                                        <p
                                            style={{
                                                color:
                                                    "#777"
                                            }}
                                        >
                                            Select a
                                            file from
                                            the
                                            explorer to
                                            view its
                                            contents.
                                        </p>
                                    )}

                                    {selectedFile && (
                                        <>
                                            <p
                                                style={{
                                                    fontWeight:
                                                        "bold"
                                                }}
                                            >
                                                {getFilePath(
                                                    selectedFile
                                                )}
                                            </p>

                                            {loadingFileContent && (
                                                <p>
                                                    Loading
                                                    file
                                                    contents...
                                                </p>
                                            )}

                                            {fileContentError && (
                                                <p
                                                    style={{
                                                        color:
                                                            "#b02a37"
                                                    }}
                                                >
                                                    {
                                                        fileContentError
                                                    }
                                                </p>
                                            )}

                                            {!loadingFileContent &&
                                                !fileContentError && (
                                                    <pre
                                                        style={{
                                                            backgroundColor:
                                                                "#f5f5f5",
                                                            padding:
                                                                "16px",
                                                            borderRadius:
                                                                "6px",
                                                            overflowX:
                                                                "auto",
                                                            maxHeight:
                                                                "600px",
                                                            overflowY:
                                                                "auto",
                                                            whiteSpace:
                                                                "pre-wrap",
                                                            wordBreak:
                                                                "break-word"
                                                        }}
                                                    >
                                                        {getContentText() ||
                                                            "No content returned."}
                                                    </pre>
                                                )}
                                        </>
                                    )}
                                </div>
                            </div>

                            {/* =================================================
                                COMMIT HISTORY
                            ================================================= */}

                            <div
                                style={{
                                    marginTop:
                                        "24px",
                                    border:
                                        "1px solid #ddd",
                                    borderRadius:
                                        "8px",
                                    padding:
                                        "16px"
                                }}
                            >
                                <div
                                    style={{
                                        display:
                                            "flex",
                                        justifyContent:
                                            "space-between",
                                        alignItems:
                                            "center",
                                        marginBottom:
                                            "16px"
                                    }}
                                >
                                    <h3
                                        style={{
                                            margin:
                                                0
                                        }}
                                    >
                                        Commit History
                                    </h3>

                                    <button
                                        onClick={
                                            loadCommits
                                        }
                                        disabled={
                                            loadingCommits
                                        }
                                    >
                                        {loadingCommits
                                            ? "Refreshing..."
                                            : "Refresh"}
                                    </button>
                                </div>

                                {commitError && (
                                    <p
                                        style={{
                                            color:
                                                "#b02a37"
                                        }}
                                    >
                                        {
                                            commitError
                                        }
                                    </p>
                                )}

                                {loadingCommits ? (
                                    <p>
                                        Loading
                                        commits...
                                    </p>
                                ) : commits.length ===
                                0 ? (
                                    <p
                                        style={{
                                            color:
                                                "#777"
                                        }}
                                    >
                                        No commits
                                        found.
                                    </p>
                                ) : (
                                    <div>
                                        {commits.map(
                                            (
                                                commit,
                                                index
                                            ) => {
                                                const sha =
                                                    getCommitSha(
                                                        commit
                                                    );

                                                return (
                                                    <div
                                                        key={
                                                            sha ||
                                                            index
                                                        }
                                                        style={{
                                                            padding:
                                                                "14px 0",
                                                            borderBottom:
                                                                "1px solid #eee"
                                                        }}
                                                    >
                                                        <strong>
                                                            {getCommitMessage(
                                                                commit
                                                            )}
                                                        </strong>

                                                        <p
                                                            style={{
                                                                margin:
                                                                    "6px 0",
                                                                color:
                                                                    "#666",
                                                                fontSize:
                                                                    "14px"
                                                            }}
                                                        >
                                                            Author:{" "}
                                                            {
                                                                getCommitAuthor(
                                                                    commit
                                                                )
                                                            }
                                                        </p>

                                                        {sha && (
                                                            <p
                                                                style={{
                                                                    margin:
                                                                        0,
                                                                    color:
                                                                        "#888",
                                                                    fontSize:
                                                                        "12px"
                                                                }}
                                                            >
                                                                SHA:{" "}
                                                                {sha}
                                                            </p>
                                                        )}
                                                    </div>
                                                );
                                            }
                                        )}
                                    </div>
                                )}
                            </div>
                        </div>
                    )}

                    {/* =================================================
                       PULL REQUESTS
          ================================================= */}

                    {linkedRepository && (
                        <GitHubPullRequests
                            projectId={projectId}
                        />
                    )}

                    {linkedRepository && (
                        <GitHubIssues
                            projectId={projectId}
                        />
                    )}
                </>
            )}
        </div>
    );
}

export default GitHub;