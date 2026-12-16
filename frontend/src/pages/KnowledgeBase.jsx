
import { useEffect, useRef, useState } from "react";
import { apiRequest } from "../api/api";
import {
    useQueryNavigation,
    readEnumParam,
    readIdParam
} from "../routes/queryParams";

const styles = {
    container: {
        textAlign: "left",
        color: "#1e293b",
        minWidth: 0
    },
    card: {
        border: "1px solid #e2e8f0",
        borderRadius: "10px",
        padding: "18px",
        marginBottom: "18px",
        backgroundColor: "#ffffff",
        overflowWrap: "anywhere"
    },
    actions: {
        display: "flex",
        flexWrap: "wrap",
        gap: "10px",
        alignItems: "center",
        margin: "12px 0"
    },
    input: {
        width: "100%",
        boxSizing: "border-box",
        padding: "10px",
        border: "1px solid #cbd5e1",
        borderRadius: "6px",
        margin: "8px 0 14px",
        backgroundColor: "#ffffff",
        color: "#1e293b"
    },
    content: {
        whiteSpace: "pre-wrap",
        overflowWrap: "anywhere",
        backgroundColor: "#f8fafc",
        padding: "14px",
        borderRadius: "6px",
        lineHeight: 1.7
    },
    muted: {
        color: "#64748b",
        fontSize: "13px"
    }
};

function formatDate(value) {
    if (!value) return "Not available";
    const date = new Date(value);
    return Number.isNaN(date.getTime())
        ? value
        : date.toLocaleString();
}

function formatSize(bytes) {
    if (bytes == null) return "Unknown";
    if (bytes < 1024) return `${bytes} B`;
    if (bytes < 1024 * 1024) {
        return `${(bytes / 1024).toFixed(2)} KB`;
    }
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function StatusBadge({ status }) {
    const colors = {
        INDEXED: "#166534",
        PENDING: "#92400e",
        PROCESSING: "#1d4ed8",
        FAILED: "#b91c1c"
    };

    return (
        <strong style={{
            color: colors[status] || "#475569",
            fontSize: "13px"
        }}>
            {status}
        </strong>
    );
}

function SourceCard({ source }) {
    return (
        <article style={styles.card}>
            <h4>
                [{source.sourceId}] {source.fileName}
            </h4>

            <p style={styles.muted}>
                Document #{source.documentId}
                {" | "}Chunk #{source.chunkIndex}
                {" | "}Chunk ID: {source.chunkId}
                {source.pageNumber != null &&
                    ` | Page ${source.pageNumber}`}
            </p>

            <div style={styles.actions}>
                <span>
                    Semantic: {Number(source.semanticScore).toFixed(4)}
                </span>
                <span>
                    Keyword: {Number(source.keywordScore).toFixed(4)}
                </span>
                <strong>
                    Relevance: {Number(source.relevanceScore).toFixed(4)}
                </strong>
            </div>

            <div style={styles.content}>
                {source.excerpt}
            </div>
        </article>
    );
}

function KnowledgeBase({ projectId }) {

    const base = `/api/projects/${projectId}/knowledge`;

    const { params, updateParams } =
        useQueryNavigation();

    const tab = readEnumParam(
        params,
        "tab",
        ["documents", "search", "ask"],
        "documents"
    );
    const [documents, setDocuments] = useState([]);
    const [role, setRole] = useState("");
    const [ready, setReady] = useState(false);

    const [busy, setBusy] = useState("");
    const [error, setError] = useState("");
    const [success, setSuccess] = useState("");

    const [file, setFile] = useState(null);
    const fileInput = useRef(null);

    const filter = readEnumParam(
        params,
        "status",
        [
            "ALL",
            "PENDING",
            "PROCESSING",
            "INDEXED",
            "FAILED"
        ],
        "ALL"
    );
    const [fileSearch, setFileSearch] = useState("");


    const [chunkPage, setChunkPage] = useState(null);

    const [chunkLoading, setChunkLoading] = useState(false);
    const [chunkError, setChunkError] = useState("");
    const [chunkReloadKey, setChunkReloadKey] = useState(0);

    const requestedDocumentId = readIdParam(
        params,
        "documentId"
    );

    const invalidDocumentId =
        params.has("documentId") &&
        requestedDocumentId === null;

    const pageValues = params.getAll("chunkPage");

    const rawChunkPage =
        pageValues.length === 1
            ? pageValues[0]
            : "0";

    const parsedChunkPage = Number(rawChunkPage);

    const requestedChunkPage =
        /^(0|[1-9]\d*)$/.test(rawChunkPage) &&
        Number.isSafeInteger(parsedChunkPage) &&
        parsedChunkPage <= 2147483647
            ? parsedChunkPage
            : 0;

    const chunkSize = Number(
        readEnumParam(
            params,
            "chunkSize",
            ["5", "10", "20", "50", "100"],
            "10"
        )
    );


    const [query, setQuery] = useState("");
    const [searchTopK, setSearchTopK] = useState(5);
    const [minimumScore, setMinimumScore] = useState(0.30);
    const [searchResult, setSearchResult] = useState(null);

    const [question, setQuestion] = useState("");
    const [instructions, setInstructions] = useState("");
    const [answerTopK, setAnswerTopK] = useState(5);
    const [answerResult, setAnswerResult] = useState(null);

    const [responseTime, setResponseTime] = useState(null);

    const activeRequest = useRef(null);
    const mounted = useRef(false);

    const canManage = role === "PROJECT_MANAGER";

    const clearMessages = () => {
        setError("");
        setSuccess("");
    };

    const loadDocuments = async (signal) => {
        const data = await apiRequest(
            `${base}/documents`,
            { signal }
        );

        if (!Array.isArray(data)) {
            throw new Error("Invalid document list received.");
        }

        if (mounted.current && !signal?.aborted) {
            setDocuments(data);
        }

        return data;
    };

    const initialize = async (signal) => {
        setReady(false);
        setRole("");
        setDocuments([]);

        const [userId, context] = await Promise.all([
            apiRequest("/api/auth/me", { signal }),
            apiRequest(
                `/api/ai/project-manager/${projectId}/context`,
                { signal }
            )
        ]);

        const member = context.members?.find(
            item => String(item.userId) === String(userId)
        );

        if (!member || member.role === "CLIENT") {
            throw new Error(
                "You do not have access to this project knowledge base."
            );
        }

        await loadDocuments(signal);

        if (mounted.current && !signal.aborted) {
            setRole(member.role);
            setReady(true);
        }
    };

    useEffect(() => {
        mounted.current = true;
        const controller = new AbortController();

        activeRequest.current = controller;
        setBusy("Loading knowledge base");

        initialize(controller.signal)
            .catch(err => {
                if (!controller.signal.aborted && mounted.current) {
                    setError(err.message);
                }
            })
            .finally(() => {
                if (activeRequest.current === controller) {
                    activeRequest.current = null;
                    if (mounted.current) setBusy("");
                }
            });

        return () => {
            mounted.current = false;
            activeRequest.current?.abort();
            activeRequest.current = null;
        };
    }, [projectId]);

    const run = async (label, operation) => {
        if (activeRequest.current) return;

        const controller = new AbortController();
        activeRequest.current = controller;

        clearMessages();
        setBusy(label);

        try {
            await operation(controller.signal);
        } catch (err) {
            if (mounted.current) {
                setError(
                    err.name === "AbortError"
                        ? "Request cancelled in browser."
                        : err.message || "Operation failed."
                );
            }
        } finally {
            if (activeRequest.current === controller) {
                activeRequest.current = null;
                if (mounted.current) setBusy("");
            }
        }
    };

    const refresh = () => run(
        "Refreshing documents",
        async signal => {
            setChunkPage(null);
            setSearchResult(null);
            setAnswerResult(null);
            await initialize(signal);
        }
    );

    const handleUpload = event => {
        event.preventDefault();

        if (!file) {
            setError("Select a document first.");
            return;
        }

        if (file.size === 0) {
            setError("Empty files are not supported.");
            return;
        }

        run("Uploading document", async signal => {
            const formData = new FormData();
            formData.append("file", file);

            await apiRequest(`${base}/documents`, {
                method: "POST",
                body: formData,
                signal,
                timeoutMs: 120000
            });

            if (!mounted.current) return;

            setFile(null);
            if (fileInput.current) {
                fileInput.current.value = "";
            }

            setSuccess("Document uploaded successfully.");
            await loadDocuments(signal);
        });
    };

    const handleIndex = (document, reindex = false) => {
        if (reindex && !window.confirm(
            `Reindex ${document.fileName}? Existing search data may be replaced.`
        )) return;

        run(
            reindex ? "Reindexing document" : "Indexing document",
            async signal => {
                setChunkPage(null);
                setSearchResult(null);
                setAnswerResult(null);

                try {
                    const data = await apiRequest(
                        `${base}/documents/${document.id}/${reindex ? "reindex" : "index"}`,
                        {
                            method: "POST",
                            signal,
                            timeoutMs: 900000
                        }
                    );

                    if (mounted.current) {
                        setSuccess(
                            `${data.fileName}: ${data.indexingStatus}`
                        );
                    }
                } finally {
                    if (!signal.aborted && mounted.current) {
                        try {
                            await loadDocuments(signal);
                        } catch {
                            setDocuments([]);
                            setReady(false);
                        }
                    }
                }
            }
        );
    };

    const handleDelete = document => {
        if (!canManage) return;

        if (!window.confirm(
            `Permanently delete ${document.fileName} and its indexed chunks?`
        )) return;

        run("Deleting document", async signal => {
            await apiRequest(
                `${base}/documents/${document.id}`,
                { method: "DELETE", signal }
            );

            if (!mounted.current) return;

            setDocuments(previous =>
                previous.filter(item => item.id !== document.id)
            );

            setChunkPage(null);
            setSearchResult(null);
            setAnswerResult(null);
            setSuccess("Document deleted successfully.");

            await loadDocuments(signal);
        });
    };

    const handleRecover = document => {
        if (!canManage) return;

        if (!window.confirm(
            `Attempt recovery of ${document.fileName}? Active indexing jobs cannot be recovered.`
        )) return;

        run("Recovering document", async signal => {
            await apiRequest(
                `${base}/documents/${document.id}/recover`,
                { method: "POST", signal }
            );

            if (!mounted.current) return;

            setChunkPage(null);
            setSearchResult(null);
            setAnswerResult(null);
            setSuccess(
                "Recovery completed. The document can be indexed again."
            );

            await loadDocuments(signal);
        });
    };

    const loadChunks = (
        documentId,
        page = 0,
        size = chunkSize
    ) => {

        if (busy) return;

        if (
            Number(documentId) === requestedDocumentId &&
            page === requestedChunkPage &&
            size === chunkSize
        ) {
            setChunkReloadKey(key => key + 1);
            return;
        }

        updateParams({
            documentId,
            chunkPage: page,
            chunkSize: size
        });
    };

    useEffect(() => {

        const controller = new AbortController();

        setChunkPage(null);
        setChunkError("");
        setChunkLoading(false);

        if (!ready || busy || tab !== "documents") {
            return () => controller.abort();
        }

        if (invalidDocumentId) {

            setChunkError("Invalid document ID.");

            return () => controller.abort();
        }

        if (requestedDocumentId === null) {
            return () => controller.abort();
        }

        const selectedDocument = documents.find(
            document =>
                Number(document.id) === requestedDocumentId
        );

        if (!selectedDocument) {

            setChunkError(
                "The requested document is unavailable in this project."
            );

            return () => controller.abort();
        }

        if (selectedDocument.indexingStatus !== "INDEXED") {

            setChunkError(
                "The requested document is not indexed."
            );

            return () => controller.abort();
        }

        const restoreChunks = async () => {

            try {

                setChunkLoading(true);

                const data = await apiRequest(
                    `${base}/documents/${requestedDocumentId}/chunks?page=${requestedChunkPage}&size=${chunkSize}`,
                    {
                        signal: controller.signal
                    }
                );

                if (
                    controller.signal.aborted ||
                    !mounted.current
                ) {
                    return;
                }

                if (
                    !data ||
                    Number(data.documentId) !== requestedDocumentId ||
                    Number(data.page) !== requestedChunkPage ||
                    !Array.isArray(data.chunks)
                ) {
                    throw new Error(
                        "Invalid document chunk response."
                    );
                }

                if (
                    Number(data.totalPages) > 0 &&
                    requestedChunkPage >= Number(data.totalPages)
                ) {
                    throw new Error(
                        "The requested chunk page is unavailable."
                    );
                }

                setChunkPage(data);

            } catch (err) {

                if (
                    !controller.signal.aborted &&
                    mounted.current
                ) {
                    setChunkError(
                        err?.message ||
                        "Failed to load document chunks."
                    );
                }

            } finally {

                if (
                    !controller.signal.aborted &&
                    mounted.current
                ) {
                    setChunkLoading(false);
                }
            }
        };

        restoreChunks();

        return () => {
            controller.abort();
        };

    }, [
        base,
        ready,
        busy,
        tab,
        documents,
        requestedDocumentId,
        invalidDocumentId,
        requestedChunkPage,
        chunkSize,
        chunkReloadKey
    ]);

    const handleSearch = event => {
        event.preventDefault();

        const topK = Number(searchTopK);
        const score = Number(minimumScore);

        if (!query.trim() || query.length > 3000) {
            setError("Enter a search query of 1–3000 characters.");
            return;
        }

        if (!Number.isInteger(topK) || topK < 1 || topK > 20 ||
            minimumScore === "" ||
            !Number.isFinite(score) || score < 0 || score > 1) {
            setError("Invalid Top K or minimum score.");
            return;
        }

        run("Searching knowledge base", async signal => {
            setSearchResult(null);

            const data = await apiRequest(`${base}/search`, {
                method: "POST",
                signal,
                timeoutMs: 180000,
                body: JSON.stringify({
                    query: query.trim(),
                    topK,
                    minimumScore: score
                })
            });

            if (mounted.current && !signal.aborted) {
                setSearchResult(data);
            }
        });
    };

    const handleAsk = event => {
        event.preventDefault();

        const topK = Number(answerTopK);

        if (!question.trim() || question.length > 5000) {
            setError("Enter a question of 1–5000 characters.");
            return;
        }

        if (instructions.length > 2000 ||
            !Number.isInteger(topK) || topK < 1 || topK > 10) {
            setError("Invalid instructions or Top K.");
            return;
        }

        run("Generating AI answer", async signal => {
            setAnswerResult(null);
            setResponseTime(null);

            const startedAt = performance.now();

            const data = await apiRequest(`${base}/ask`, {
                method: "POST",
                signal,
                timeoutMs: 300000,
                body: JSON.stringify({
                    question: question.trim(),
                    instructions: instructions.trim(),
                    topK
                })
            });

            if (mounted.current && !signal.aborted) {
                setAnswerResult(data);
                setResponseTime(
                    ((performance.now() - startedAt) / 1000).toFixed(2)
                );
            }
        });
    };

    const copyAnswer = async () => {
        if (!answerResult) return;

        const text = [
            "DevAI Hub - Knowledge Base",
            `Question: ${answerResult.question}`,
            "",
            answerResult.answer,
            "",
            "Sources:",
            ...(answerResult.sources || []).map(source =>
                `[${source.sourceId}] ${source.fileName}` +
                ` | Chunk ${source.chunkIndex}` +
                (source.pageNumber != null
                    ? ` | Page ${source.pageNumber}` : "") +
                `\n${source.excerpt}`
            ),
            "",
            "Limitations:",
            ...(answerResult.limitations || [])
        ].join("\n");

        try {
            await navigator.clipboard.writeText(text);
            setSuccess("Answer copied successfully.");
        } catch {
            setError("Unable to copy answer.");
        }
    };

    const visibleDocuments = documents.filter(document =>
        (filter === "ALL" || document.indexingStatus === filter) &&
        document.fileName.toLowerCase().includes(
            fileSearch.toLowerCase()
        )
    );

    const metrics = [
        ["Documents", documents.length],
        ["Indexed", documents.filter(
            d => d.indexingStatus === "INDEXED"
        ).length],
        ["Pending", documents.filter(
            d => d.indexingStatus === "PENDING"
        ).length],
        ["Processing", documents.filter(
            d => d.indexingStatus === "PROCESSING"
        ).length],
        ["Failed", documents.filter(
            d => d.indexingStatus === "FAILED"
        ).length]
    ];

    return (
        <div style={styles.container}>
            <h1>Knowledge Base</h1>

            <p style={styles.muted}>
                Project documentation, hybrid retrieval and
                retrieval-augmented AI question answering.
            </p>

            <div style={styles.actions}>
                <button disabled={!!busy} onClick={refresh}>
                    Refresh Knowledge Base
                </button>
                {role && <span>Project role: {role}</span>}
            </div>

            {busy && (
                <p role="status">
                    {busy}... Please wait.
                    {(busy === "Searching knowledge base" ||
                        busy === "Generating AI answer") && (
                        <button
                            style={{ marginLeft: "12px" }}
                            onClick={() => activeRequest.current?.abort()}
                        >
                            Cancel
                        </button>
                    )}
                </p>
            )}

            {error && (
                <p role="alert" style={{ color: "#b91c1c" }}>
                    {error}
                </p>
            )}

            {success && (
                <p role="status" style={{ color: "#166534" }}>
                    {success}
                </p>
            )}

            {!ready ? (
                <p>
                    {busy
                        ? "Loading project access..."
                        : "Knowledge Base is unavailable. Refresh to retry."}
                </p>
            ) : (
                <>
                    <div style={{
                        display: "grid",
                        gridTemplateColumns:
                            "repeat(auto-fit, minmax(110px, 1fr))",
                        gap: "10px"
                    }}>
                        {metrics.map(([label, value]) => (
                            <div key={label} style={styles.card}>
                                <div style={styles.muted}>{label}</div>
                                <h2>{value}</h2>
                            </div>
                        ))}
                    </div>

                    <nav style={styles.actions}>
                        {[
                            ["documents", "Documents"],
                            ["search", "Hybrid Search"],
                            ["ask", "Ask AI"]
                        ].map(([id, label]) => (
                            <button
                                key={id}
                                disabled={!!busy || tab === id}
                                onClick={() => {
                                    updateParams({
                                        tab: id
                                    });
                                    clearMessages();
                                }}
                            >
                                {label}
                            </button>
                        ))}
                    </nav>
                    {tab === "documents" && (
                        <>
                            <section style={styles.card}>
                                <h3>Upload Document</h3>

                                <form onSubmit={handleUpload}>
                                    <input
                                        ref={fileInput}
                                        type="file"
                                        disabled={!!busy}
                                        onChange={event =>
                                            setFile(event.target.files?.[0] || null)
                                        }
                                    />

                                    {file && (
                                        <p>
                                            {file.name} — {formatSize(file.size)}
                                        </p>
                                    )}

                                    <div style={styles.actions}>
                                        <button
                                            type="submit"
                                            disabled={!!busy || !file}
                                        >
                                            Upload Document
                                        </button>
                                    </div>
                                </form>

                                <p style={styles.muted}>
                                    File types and size limits are
                                    validated by the backend.
                                </p>
                            </section>

                            <section style={styles.card}>
                                <h3>Project Documents</h3>

                                <input
                                    style={styles.input}
                                    placeholder="Filter by filename..."
                                    value={fileSearch}
                                    onChange={event =>
                                        setFileSearch(event.target.value)
                                    }
                                />

                                <select
                                    style={styles.input}
                                    value={filter}
                                    onChange={event =>
                                        updateParams({
                                            status: event.target.value
                                        })
                                    }
                                >
                                    {[
                                        "ALL", "PENDING", "PROCESSING",
                                        "INDEXED", "FAILED"
                                    ].map(status => (
                                        <option key={status} value={status}>
                                            {status}
                                        </option>
                                    ))}
                                </select>

                                {!visibleDocuments.length && (
                                    <p>No matching documents found.</p>
                                )}

                                {visibleDocuments.map(document => (
                                    <article
                                        key={document.id}
                                        style={styles.card}
                                    >
                                        <h3>{document.fileName}</h3>

                                        <StatusBadge
                                            status={document.indexingStatus}
                                        />

                                        <p>
                                            Document ID: {document.id}
                                            {" | "}{formatSize(document.fileSize)}
                                        </p>

                                        <p>
                                            Characters: {document.characterCount}
                                            {" | "}Chunks: {document.chunkCount}
                                        </p>

                                        <p>
                                            Uploaded by: {document.uploadedByName}
                                        </p>

                                        <p style={styles.muted}>
                                            Uploaded: {formatDate(document.createdAt)}
                                            <br />
                                            Updated: {formatDate(document.updatedAt)}
                                            <br />
                                            Indexed: {formatDate(document.indexedAt)}
                                        </p>

                                        {document.embeddingModel && (
                                            <p>
                                                Model: {document.embeddingModel}
                                                {" | "}
                                                Dimensions: {document.embeddingDimensions}
                                            </p>
                                        )}

                                        {document.failureReason && (
                                            <p style={{ color: "#b91c1c" }}>
                                                {document.failureReason}
                                            </p>
                                        )}

                                        <div style={styles.actions}>
                                            {["PENDING", "FAILED"].includes(
                                                document.indexingStatus
                                            ) && (
                                                <button
                                                    disabled={!!busy}
                                                    onClick={() =>
                                                        handleIndex(document)
                                                    }
                                                >
                                                    {document.indexingStatus === "FAILED"
                                                        ? "Retry Indexing"
                                                        : "Index Document"}
                                                </button>
                                            )}

                                            {document.indexingStatus === "INDEXED" && (
                                                <>
                                                    <button
                                                        disabled={!!busy}
                                                        onClick={() =>
                                                            loadChunks(document.id)
                                                        }
                                                    >
                                                        View Chunks
                                                    </button>

                                                    <button
                                                        disabled={!!busy}
                                                        onClick={() =>
                                                            handleIndex(document, true)
                                                        }
                                                    >
                                                        Reindex
                                                    </button>
                                                </>
                                            )}

                                            {canManage &&
                                                document.indexingStatus === "PROCESSING" && (
                                                    <button
                                                        disabled={!!busy}
                                                        onClick={() =>
                                                            handleRecover(document)
                                                        }
                                                    >
                                                        Recover Indexing
                                                    </button>
                                                )}

                                            {canManage &&
                                                document.indexingStatus !== "PROCESSING" && (
                                                    <button
                                                        disabled={!!busy}
                                                        onClick={() =>
                                                            handleDelete(document)
                                                        }
                                                    >
                                                        Delete
                                                    </button>
                                                )}
                                        </div>
                                    </article>
                                ))}
                            </section>

                            {params.has("documentId") && (

                                <section style={styles.card}>

                                    <div style={styles.actions}>

                                        <button
                                            disabled={!!busy}
                                            onClick={() =>
                                                updateParams({
                                                    documentId: null,
                                                    chunkPage: null,
                                                    chunkSize: null
                                                })
                                            }
                                        >
                                            Close Chunk Explorer
                                        </button>

                                        {requestedDocumentId !== null && (
                                            <button
                                                disabled={!!busy || chunkLoading}
                                                onClick={() =>
                                                    setChunkReloadKey(key => key + 1)
                                                }
                                            >
                                                Refresh Chunks
                                            </button>
                                        )}

                                    </div>

                                    {chunkLoading && (
                                        <p>Loading document chunks...</p>
                                    )}

                                    {chunkError && (
                                        <p style={{ color: "#b91c1c" }}>
                                            {chunkError}
                                        </p>
                                    )}

                                </section>
                            )}

                            {chunkPage &&
                                !busy &&
                                !chunkLoading &&
                                !chunkError &&
                                Number(chunkPage.documentId) === requestedDocumentId &&
                                Number(chunkPage.page) === requestedChunkPage &&
                                (
                                <section style={styles.card}>
                                    <h2>Chunk Explorer</h2>
                                    <h3>{chunkPage.fileName}</h3>

                                    <p>
                                        Total chunks: {chunkPage.totalElements}
                                        {" | "}Page {chunkPage.page + 1}
                                        {" of "}{chunkPage.totalPages}
                                    </p>

                                    <div style={styles.actions}>
                                        <button
                                            disabled={
                                                !!busy ||
                                                chunkLoading ||
                                                chunkPage.page === 0
                                            }
                                            onClick={() =>
                                                loadChunks(
                                                    chunkPage.documentId,
                                                    chunkPage.page - 1
                                                )
                                            }
                                        >
                                            Previous
                                        </button>

                                        <button
                                            disabled={
                                                !!busy ||
                                                chunkLoading ||
                                                !chunkPage.hasNext
                                            }
                                            onClick={() =>
                                                loadChunks(
                                                    chunkPage.documentId,
                                                    chunkPage.page + 1
                                                )
                                            }
                                        >
                                            Next
                                        </button>
                                        <select
                                            value={chunkSize}
                                            disabled={!!busy || chunkLoading}
                                            onChange={event => {
                                                const size = Number(event.target.value);

                                                loadChunks(
                                                    chunkPage.documentId,
                                                    0,
                                                    size
                                                );
                                            }}
                                        >
                                            {[5, 10, 20, 50, 100].map(size => (
                                                <option key={size} value={size}>
                                                    {size} per page
                                                </option>
                                            ))}
                                        </select>


                                    </div>

                                    {chunkPage.chunks?.map(chunk => (
                                        <article
                                            key={chunk.chunkId}
                                            style={styles.card}
                                        >
                                            <h4>Chunk #{chunk.chunkIndex}</h4>

                                            <p style={styles.muted}>
                                                ID: {chunk.chunkId}
                                                {" | "}Characters: {chunk.characterCount}
                                                {" | "}Offsets: {chunk.startOffset}
                                                {"–"}{chunk.endOffset}
                                                {" | "}Dimensions: {chunk.embeddingDimensions}
                                                {chunk.pageNumber != null &&
                                                    ` | Page ${chunk.pageNumber}`}
                                            </p>

                                            <div style={styles.content}>
                                                {chunk.content}
                                            </div>
                                        </article>
                                    ))}
                                </section>
                            )}
                        </>
                    )}

                    {tab === "search" && (
                        <>
                            <section style={styles.card}>
                                <h3>Hybrid Knowledge Search</h3>

                                <form onSubmit={handleSearch}>
                                    <label>
                                        Search Query
                                        <textarea
                                            style={styles.input}
                                            rows={4}
                                            required
                                            maxLength={3000}
                                            disabled={!!busy}
                                            value={query}
                                            onChange={event =>
                                                setQuery(event.target.value)
                                            }
                                        />
                                    </label>

                                    <label>
                                        Top K (1–20)
                                        <input
                                            style={styles.input}
                                            type="number"
                                            min={1}
                                            max={20}
                                            required
                                            disabled={!!busy}
                                            value={searchTopK}
                                            onChange={event =>
                                                setSearchTopK(event.target.value)
                                            }
                                        />
                                    </label>

                                    <label>
                                        Minimum Relevance Score (0–1)
                                        <input
                                            style={styles.input}
                                            type="number"
                                            min={0}
                                            max={1}
                                            step={0.01}
                                            required
                                            disabled={!!busy}
                                            value={minimumScore}
                                            onChange={event =>
                                                setMinimumScore(event.target.value)
                                            }
                                        />
                                    </label>

                                    <button
                                        type="submit"
                                        disabled={!!busy || !query.trim()}
                                    >
                                        Search Knowledge Base
                                    </button>
                                </form>
                            </section>

                            {searchResult && (
                                <section style={styles.card}>
                                    <h3>Search Results</h3>

                                    <p>Query: {searchResult.query}</p>

                                    <p>
                                        Candidates: {searchResult.totalCandidates}
                                        {" | "}Results: {searchResult.returnedResults}
                                    </p>

                                    {!searchResult.results?.length && (
                                        <p>No relevant knowledge found.</p>
                                    )}

                                    {searchResult.results?.map(source => (
                                        <SourceCard
                                            key={source.chunkId}
                                            source={source}
                                        />
                                    ))}
                                </section>
                            )}
                        </>
                    )}

                    {tab === "ask" && (
                        <>
                            <section style={styles.card}>
                                <h3>AI Knowledge Assistant</h3>

                                <form onSubmit={handleAsk}>
                                    <label>
                                        Your Question
                                        <textarea
                                            style={styles.input}
                                            rows={5}
                                            maxLength={5000}
                                            required
                                            disabled={!!busy}
                                            value={question}
                                            onChange={event =>
                                                setQuestion(event.target.value)
                                            }
                                            placeholder="How does this project authenticate users?"
                                        />
                                    </label>

                                    <label>
                                        Additional Instructions (optional)
                                        <textarea
                                            style={styles.input}
                                            rows={3}
                                            maxLength={2000}
                                            disabled={!!busy}
                                            value={instructions}
                                            onChange={event =>
                                                setInstructions(event.target.value)
                                            }
                                        />
                                    </label>

                                    <label>
                                        Maximum Retrieved Chunks (1–10)
                                        <input
                                            style={styles.input}
                                            type="number"
                                            min={1}
                                            max={10}
                                            required
                                            disabled={!!busy}
                                            value={answerTopK}
                                            onChange={event =>
                                                setAnswerTopK(event.target.value)
                                            }
                                        />
                                    </label>

                                    <button
                                        type="submit"
                                        disabled={!!busy || !question.trim()}
                                    >
                                        Ask Knowledge Base
                                    </button>
                                </form>

                                <p style={styles.muted}>
                                    Relevant document excerpts may be sent
                                    to the configured AI provider.
                                    Review generated answers against their sources.
                                </p>
                            </section>

                            {answerResult && (
                                <section style={styles.card}>
                                    <h2>AI Generated Answer</h2>

                                    <p style={{
                                        color: answerResult.sufficientContext
                                            ? "#166534"
                                            : "#92400e"
                                    }}>
                                        {answerResult.sufficientContext
                                            ? "AI reports sufficient context"
                                            : "Insufficient knowledge context"}
                                    </p>

                                    <p style={styles.muted}>
                                        Retrieved chunks: {answerResult.retrievedChunks}
                                        {" | "}{formatDate(answerResult.generatedAt)}
                                        {responseTime && ` | ${responseTime}s`}
                                    </p>

                                    <strong>{answerResult.question}</strong>

                                    <div style={styles.content}>
                                        {answerResult.answer}
                                    </div>

                                    <div style={styles.actions}>
                                        <button onClick={copyAnswer}>
                                            Copy Answer
                                        </button>
                                    </div>

                                    <h3>
                                        Cited Sources ({answerResult.sources?.length || 0})
                                    </h3>

                                    {!answerResult.sources?.length && (
                                        <p>No cited sources returned.</p>
                                    )}

                                    {answerResult.sources?.map(source => (
                                        <SourceCard
                                            key={source.sourceId}
                                            source={source}
                                        />
                                    ))}

                                    {!!answerResult.limitations?.length && (
                                        <section style={styles.card}>
                                            <h3>Limitations</h3>

                                            <ul>
                                                {answerResult.limitations.map(
                                                    (item, index) => (
                                                        <li key={index}>{item}</li>
                                                    )
                                                )}
                                            </ul>
                                        </section>
                                    )}
                                </section>
                            )}
                        </>
                    )}
                </>
            )}
        </div>
    );
}

export default KnowledgeBase;
