
import {
    useEffect,
    useLayoutEffect,
    useRef,
    useState
} from "react";

import { apiRequest } from "../api/api";

import {
    useQueryNavigation,
    readEnumParam
} from "../routes/queryParams";

const OPERATIONS = [
    { id: "analyze", label: "Project Analysis", icon: "📊" },
    { id: "generate-tasks", label: "Generate Tasks", icon: "📝" },
    { id: "decompose-task", label: "Task Decomposition", icon: "🧩" },
    { id: "prioritize", label: "Task Prioritization", icon: "🎯" },
    { id: "plan-sprint", label: "Sprint Planning", icon: "📅" },
    { id: "workload", label: "Workload Analysis", icon: "👥" },
    { id: "allocate-tasks", label: "Task Allocation", icon: "📋" },
    { id: "risks", label: "Risk Analysis", icon: "⚠️" },
    { id: "deadlines", label: "Deadline Analysis", icon: "⏳" },
    { id: "report", label: "Status Report", icon: "📄" }
];

const METRICS = [
    ["totalTasks", "Total Tasks"],
    ["completedTasks", "Completed Tasks"],
    ["pendingTasks", "Pending Tasks"],
    ["overdueTasks", "Overdue Tasks"],
    ["dueSoonTasks", "Due Soon"],
    ["criticalOpenTasks", "Critical Open Tasks"],
    ["completionPercentage", "Completion"],
    ["totalSprints", "Total Sprints"],
    ["activeSprints", "Active Sprints"],
    ["completedSprints", "Completed Sprints"],
    ["totalMembers", "Team Members"]
];

const panelStyle = {
    border: "1px solid #e2e8f0",
    borderRadius: "10px",
    padding: "18px",
    marginBottom: "20px",
    backgroundColor: "#ffffff",
    textAlign: "left"
};

const inputStyle = {
    width: "100%",
    boxSizing: "border-box",
    padding: "10px",
    border: "1px solid #cbd5e1",
    borderRadius: "6px",
    marginTop: "6px",
    marginBottom: "14px"
};

const buttonStyle = {
    padding: "10px 16px",
    border: "1px solid #cbd5e1",
    borderRadius: "6px",
    cursor: "pointer"
};

const formatLabel = (value) =>
    String(value || "").replaceAll("_", " ");

function AIProjectManager({ projectId }) {
    const [context, setContext] = useState(null);
    const [contextLoading, setContextLoading] = useState(true);
    const [contextError, setContextError] = useState("");

    const { params, updateParams } =
        useQueryNavigation();

    const operation = readEnumParam(
        params,
        "operation",
        OPERATIONS.map(item => item.id),
        "analyze"
    );
    const [instructions, setInstructions] = useState("");
    const [taskId, setTaskId] = useState("");
    const [sprintId, setSprintId] = useState("");
    const [maxSuggestions, setMaxSuggestions] = useState(10);

    const [result, setResult] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [responseTime, setResponseTime] = useState(null);
    const [copyStatus, setCopyStatus] = useState("");

    const [refreshKey, setRefreshKey] = useState(0);

    const activeRequest = useRef(null);

    const baseUrl = `/api/ai/project-manager/${projectId}`;

    useEffect(() => {
        const controller = new AbortController();
        let cancelled = false;

        const loadContext = async () => {
            setContextLoading(true);
            setContextError("");
            setContext(null);

            try {
                const data = await apiRequest(
                    `/api/ai/project-manager/${projectId}/context`,
                    { signal: controller.signal }
                );

                if (!cancelled) {
                    setContext(data);
                }
            } catch (err) {
                if (!cancelled && err.name !== "AbortError") {
                    setContextError(
                        err.message || "Unable to load project context."
                    );
                }
            } finally {
                if (!cancelled) {
                    setContextLoading(false);
                }
            }
        };

        loadContext();

        return () => {
            cancelled = true;
            controller.abort();
        };
    }, [projectId, refreshKey]);


    useLayoutEffect(() => {

        setInstructions("");
        setTaskId("");
        setSprintId("");

        setResult(null);
        setError("");
        setCopyStatus("");
        setResponseTime(null);
        setLoading(false);

        return () => {

            const controller = activeRequest.current;

            activeRequest.current = null;

            controller?.abort();
        };

    }, [projectId, operation]);


    const handleOperationChange = (nextOperation) => {

        if (loading || activeRequest.current) return;

        if (nextOperation === operation) return;

        if (!OPERATIONS.some(
            item => item.id === nextOperation
        )) {
            return;
        }

        updateParams({
            operation: nextOperation
        });
    };

    const handleSubmit = async (event) => {
        event.preventDefault();

        if (activeRequest.current || loading || !context) return;

        if (instructions.length > 12000) {
            setError("Instructions cannot exceed 12,000 characters.");
            return;
        }

        const limit = Number(maxSuggestions);

        if (!Number.isInteger(limit) || limit < 1 || limit > 20) {
            setError("Maximum suggestions must be between 1 and 20.");
            return;
        }

        if (operation === "decompose-task" &&
            (!Number.isSafeInteger(Number(taskId)) || Number(taskId) <= 0)) {
            setError("Enter a valid task ID.");
            return;
        }

        if (operation === "plan-sprint" && sprintId &&
            (!Number.isSafeInteger(Number(sprintId)) || Number(sprintId) <= 0)) {
            setError("Enter a valid sprint ID.");
            return;
        }

        const requestBody = {
            instructions: instructions.trim(),
            maxSuggestions: limit,
            taskId: operation === "decompose-task"
                ? Number(taskId)
                : null,
            sprintId: operation === "plan-sprint" && sprintId
                ? Number(sprintId)
                : null
        };

        const controller = new AbortController();
        activeRequest.current = controller;

        setLoading(true);
        setError("");
        setResult(null);
        setCopyStatus("");
        setResponseTime(null);

        const startedAt = performance.now();

        try {
            const data = await apiRequest(
                `${baseUrl}/${operation}`,
                {
                    method: "POST",
                    signal: controller.signal,
                    timeoutMs: 180000,
                    body: JSON.stringify(requestBody)
                }
            );

            if (
                activeRequest.current === controller &&
                !controller.signal.aborted
            ) {
                setResult(data);

                setResponseTime(
                    ((performance.now() - startedAt) / 1000).toFixed(2)
                );
            }
        } catch (err) {

            if (activeRequest.current !== controller) {
                return;
            }

            setError(
                err.name === "AbortError"
                    ? "Request cancelled. You can submit again."
                    : err.message || "AI operation failed. Please try again."
            );
        } finally {
            if (activeRequest.current === controller) {
                activeRequest.current = null;
                setLoading(false);
            }
        }
    };

    const handleCopyReport = async () => {
        if (!result) return;

        const report = [
            "DevAI Hub - AI Project Manager",
            `Project: ${context?.projectName || context?.name || projectId}`,
            `Operation: ${formatLabel(result.mode)}`,
            `Date: ${result.analysisDate || ""}`,
            "",
            "SUMMARY",
            result.summary || "",
            "",
            "PROJECT METRICS",
            ...METRICS.map(([key, label]) =>
                `${label}: ${result.metrics?.[key] ?? "N/A"}`
            ),
            "",
            "RECOMMENDATIONS",
            ...(result.recommendations || []).map((item, index) =>
                [
                    `${index + 1}. ${item.title || "Recommendation"}`,
                    `Priority: ${item.priority || "Not specified"}`,
                    item.description || "",
                    `Reasoning: ${item.reasoning || ""}`,
                    item.taskId != null ? `Task ID: ${item.taskId}` : "",
                    item.sprintId != null ? `Sprint ID: ${item.sprintId}` : "",
                    item.suggestedAssigneeId != null
                        ? `Suggested assignee ID: ${item.suggestedAssigneeId}`
                        : "",
                    ...(item.actionItems || []).map(action => `- ${action}`)
                ].filter(Boolean).join("\n")
            ),
            "",
            "LIMITATIONS",
            ...(result.limitations || [])
        ].join("\n");

        try {
            await navigator.clipboard.writeText(report);
            setCopyStatus("Report copied successfully.");
        } catch {
            setCopyStatus("Unable to copy. Please copy the results manually.");
        }
    };

    const metrics = result?.metrics || context?.metrics;

    const recommendations = Array.isArray(result?.recommendations)
        ? result.recommendations
        : [];

    const limitations = Array.isArray(result?.limitations)
        ? result.limitations
        : [];

    const selectedOperation = OPERATIONS.find(
        item => item.id === operation
    );

    const priorityColors = {
        CRITICAL: "#b91c1c",
        HIGH: "#c2410c",
        MEDIUM: "#a16207",
        LOW: "#2563eb"
    };

    return (
        <div style={{ textAlign: "left", minWidth: 0 }}>
            <h1 style={{ marginBottom: "8px" }}>
                AI Project Manager
            </h1>

            <p style={{ color: "#64748b" }}>
                Intelligent project analysis, planning, task management
                and decision support.
            </p>

            {/* Project Context */}
            <section style={panelStyle}>
                <div style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    gap: "12px",
                    flexWrap: "wrap"
                }}>
                    <h3>
                        {context?.projectName ||
                            context?.name ||
                            `Project #${projectId}`}
                    </h3>

                    <button
                        type="button"
                        style={buttonStyle}
                        disabled={loading || contextLoading}
                        onClick={() => {
                            setResult(null);
                            setError("");
                            setCopyStatus("");
                            setResponseTime(null);
                            setRefreshKey(previous => previous + 1);
                        }}
                    >
                        Refresh Project Data
                    </button>
                </div>

                {contextLoading && <p>Loading project context...</p>}

                {contextError && (
                    <p role="alert" style={{ color: "#b91c1c" }}>
                        {contextError}
                    </p>
                )}

                {context?.description && (
                    <p>{context.description}</p>
                )}

                {metrics && (
                    <div style={{
                        display: "grid",
                        gridTemplateColumns:
                            "repeat(auto-fit, minmax(130px, 1fr))",
                        gap: "12px"
                    }}>
                        {METRICS.map(([key, label]) => (
                            <div key={key} style={{
                                padding: "14px",
                                border: "1px solid #e2e8f0",
                                borderRadius: "8px",
                                backgroundColor: "#f8fafc"
                            }}>
                                <div style={{
                                    fontSize: "13px",
                                    color: "#64748b"
                                }}>
                                    {label}
                                </div>

                                <strong style={{
                                    display: "block",
                                    fontSize: "24px",
                                    marginTop: "6px",
                                    color: "#0f172a"
                                }}>
                                    {metrics[key] ?? "—"}
                                    {key === "completionPercentage" &&
                                    metrics[key] != null ? "%" : ""}
                                </strong>
                            </div>
                        ))}
                    </div>
                )}
            </section>

            {/* Operation Selection */}
            <section style={panelStyle}>
                <h3>AI Management Tools</h3>

                <div style={{
                    display: "grid",
                    gridTemplateColumns:
                        "repeat(auto-fit, minmax(175px, 1fr))",
                    gap: "10px"
                }}>
                    {OPERATIONS.map(item => (
                        <button
                            key={item.id}
                            type="button"
                            disabled={loading}
                            aria-pressed={operation === item.id}
                            onClick={() => handleOperationChange(item.id)}
                            style={{
                                ...buttonStyle,
                                textAlign: "left",
                                backgroundColor: operation === item.id
                                    ? "#dbeafe"
                                    : "#f8fafc",
                                borderColor: operation === item.id
                                    ? "#2563eb"
                                    : "#cbd5e1",
                                color: "#1e293b",
                                fontWeight: operation === item.id
                                    ? "bold"
                                    : "normal"
                            }}
                        >
                            {item.icon} {item.label}
                        </button>
                    ))}
                </div>
            </section>

            {/* Request Form */}
            <section style={panelStyle}>
                <h3>
                    {selectedOperation?.icon} {selectedOperation?.label}
                </h3>

                <form onSubmit={handleSubmit}>
                    {operation === "decompose-task" && (
                        <label style={{ display: "block" }}>
                            Select Task

                            <select
                                required
                                disabled={loading}
                                value={taskId}
                                onChange={event =>
                                    setTaskId(event.target.value)
                                }
                                style={inputStyle}
                            >
                                <option value="">Select a project task</option>

                                {(context?.tasks || []).map(task => (
                                    <option key={task.id} value={task.id}>
                                        #{task.id} - {task.title} ({task.status})
                                    </option>
                                ))}
                            </select>
                        </label>
                    )}

                    {operation === "plan-sprint" && (
                        <label style={{ display: "block" }}>
                            Select Sprint (optional)

                            <select
                                disabled={loading}
                                value={sprintId}
                                onChange={event =>
                                    setSprintId(event.target.value)
                                }
                                style={inputStyle}
                            >
                                <option value="">
                                    Generate a new sprint plan
                                </option>

                                {(context?.sprints || []).map(sprint => (
                                    <option key={sprint.id} value={sprint.id}>
                                        #{sprint.id} - {sprint.name} ({sprint.status})
                                    </option>
                                ))}
                            </select>
                        </label>
                    )}

                    <label style={{ display: "block" }}>
                        Additional Instructions (optional)

                        <textarea
                            rows={5}
                            maxLength={12000}
                            disabled={loading}
                            value={instructions}
                            onChange={event =>
                                setInstructions(event.target.value)
                            }
                            placeholder="Describe any specific requirements, constraints or goals..."
                            style={{
                                ...inputStyle,
                                resize: "vertical",
                                marginBottom: "4px"
                            }}
                        />
                    </label>

                    <div style={{
                        fontSize: "12px",
                        color: "#64748b",
                        textAlign: "right",
                        marginBottom: "14px"
                    }}>
                        {instructions.length} / 12000 characters
                    </div>

                    <label style={{ display: "block" }}>
                        Maximum Suggestions

                        <input
                            type="number"
                            min="1"
                            max="20"
                            step="1"
                            required
                            disabled={loading}
                            value={maxSuggestions}
                            onChange={event =>
                                setMaxSuggestions(event.target.value)
                            }
                            style={{
                                ...inputStyle,
                                maxWidth: "160px",
                                display: "block"
                            }}
                        />
                    </label>

                    <div style={{
                        display: "flex",
                        gap: "10px",
                        flexWrap: "wrap"
                    }}>
                        <button
                            type="submit"
                            disabled={loading || contextLoading || !context}
                            style={{
                                ...buttonStyle,
                                backgroundColor: "#2563eb",
                                color: "#ffffff",
                                border: "none",
                                opacity: loading || !context ? 0.6 : 1
                            }}
                        >
                            {loading
                                ? "AI is processing..."
                                : `Run ${selectedOperation?.label}`}
                        </button>

                        {loading && (
                            <button
                                type="button"
                                style={buttonStyle}
                                onClick={() =>
                                    activeRequest.current?.abort()
                                }
                            >
                                Cancel
                            </button>
                        )}
                    </div>
                </form>

                {loading && (
                    <p role="status" style={{ color: "#64748b" }}>
                        Analyzing project information. Please wait...
                    </p>
                )}

                {error && (
                    <p role="alert" style={{
                        color: "#b91c1c",
                        backgroundColor: "#fef2f2",
                        padding: "12px",
                        borderRadius: "6px"
                    }}>
                        {error}
                    </p>
                )}
            </section>

            {/* AI Results */}
            {result && (
                <section style={panelStyle}>
                    <div style={{
                        display: "flex",
                        justifyContent: "space-between",
                        alignItems: "center",
                        flexWrap: "wrap",
                        gap: "12px"
                    }}>
                        <h2>AI Analysis Results</h2>

                        <button
                            type="button"
                            onClick={handleCopyReport}
                            style={buttonStyle}
                        >
                            Copy Report
                        </button>
                    </div>

                    {copyStatus && <p role="status">{copyStatus}</p>}

                    <p style={{
                        color: "#64748b",
                        fontSize: "13px"
                    }}>
                        {formatLabel(result.mode)} | {result.analysisDate}
                        {responseTime && ` | ${responseTime}s`}
                    </p>

                    <h3>Summary</h3>

                    <div style={{
                        padding: "16px",
                        backgroundColor: "#f8fafc",
                        borderRadius: "8px",
                        whiteSpace: "pre-wrap",
                        overflowWrap: "anywhere",
                        lineHeight: 1.7
                    }}>
                        {result.summary || "No summary provided."}
                    </div>

                    <h3>
                        Recommendations ({recommendations.length})
                    </h3>

                    {recommendations.length === 0 && (
                        <p>No recommendations returned for this operation.</p>
                    )}

                    {recommendations.map((item, index) => (
                        <article key={index} style={{
                            ...panelStyle,
                            overflowWrap: "anywhere"
                        }}>
                            <div style={{
                                display: "flex",
                                justifyContent: "space-between",
                                gap: "10px",
                                flexWrap: "wrap",
                                alignItems: "center"
                            }}>
                                <h4 style={{ margin: 0 }}>
                                    {index + 1}. {item.title}
                                </h4>

                                {item.priority && (
                                    <strong style={{
                                        color: priorityColors[
                                            String(item.priority).toUpperCase()
                                            ] || "#475569",
                                        fontSize: "13px"
                                    }}>
                                        {item.priority}
                                    </strong>
                                )}
                            </div>

                            <p style={{ whiteSpace: "pre-wrap" }}>
                                {item.description}
                            </p>

                            {item.taskId != null && (
                                <p><strong>Task ID:</strong> {item.taskId}</p>
                            )}

                            {item.sprintId != null && (
                                <p><strong>Sprint ID:</strong> {item.sprintId}</p>
                            )}

                            {item.suggestedAssigneeId != null && (
                                <p>
                                    <strong>Suggested Assignee ID:</strong>{" "}
                                    {item.suggestedAssigneeId}
                                </p>
                            )}

                            {item.reasoning && (
                                <div>
                                    <strong>Reasoning</strong>
                                    <p style={{ whiteSpace: "pre-wrap" }}>
                                        {item.reasoning}
                                    </p>
                                </div>
                            )}

                            {Array.isArray(item.actionItems) &&
                                item.actionItems.length > 0 && (
                                    <div>
                                        <strong>Action Items</strong>
                                        <ul style={{ paddingLeft: "22px" }}>
                                            {item.actionItems.map(
                                                (action, actionIndex) => (
                                                    <li key={actionIndex}
                                                        style={{ marginBottom: "6px" }}>
                                                        {action}
                                                    </li>
                                                )
                                            )}
                                        </ul>
                                    </div>
                                )}
                        </article>
                    ))}

                    {limitations.length > 0 && (
                        <div style={{
                            padding: "16px",
                            backgroundColor: "#fffbeb",
                            border: "1px solid #fde68a",
                            borderRadius: "8px"
                        }}>
                            <strong>Limitations</strong>
                            <ul style={{ paddingLeft: "22px" }}>
                                {limitations.map((item, index) => (
                                    <li key={index}>{item}</li>
                                ))}
                            </ul>
                        </div>
                    )}

                    <p style={{
                        fontSize: "13px",
                        color: "#64748b",
                        marginTop: "20px"
                    }}>
                        AI recommendations are advisory. Review them before
                        making changes to project tasks, sprints or assignments.
                    </p>
                </section>
            )}
        </div>
    );
}

export default AIProjectManager;
