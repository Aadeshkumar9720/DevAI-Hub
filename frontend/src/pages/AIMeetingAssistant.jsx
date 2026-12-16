import {
    useEffect,
    useLayoutEffect,
    useRef,
    useState
} from "react";
import { apiRequest } from "../api/api";
import {
    useQueryNavigation,
    readIdParam
} from "../routes/queryParams";

const MAX_TRANSCRIPT = 30000;
const MAX_INSTRUCTIONS = 3000;

const styles = {
    container: {
        maxWidth: "1100px",
        margin: "0 auto",
        textAlign: "left",
        color: "#1f2937"
    },
    card: {
        padding: "22px",
        marginBottom: "20px",
        border: "1px solid #e2e8f0",
        borderRadius: "12px",
        backgroundColor: "#ffffff",
        overflowWrap: "anywhere"
    },
    input: {
        width: "100%",
        padding: "12px",
        marginTop: "8px",
        boxSizing: "border-box",
        border: "1px solid #cbd5e1",
        borderRadius: "8px",
        backgroundColor: "#ffffff",
        color: "#1f2937"
    },
    button: {
        padding: "10px 16px",
        border: "1px solid #cbd5e1",
        borderRadius: "8px",
        backgroundColor: "#ffffff",
        color: "#334155",
        cursor: "pointer"
    },
    primaryButton: {
        padding: "10px 16px",
        border: "none",
        borderRadius: "8px",
        backgroundColor: "#2563eb",
        color: "#ffffff",
        cursor: "pointer"
    },
    actions: {
        display: "flex",
        flexWrap: "wrap",
        gap: "10px",
        marginTop: "16px"
    },
    muted: {
        color: "#64748b",
        fontSize: "13px"
    },
    error: {
        padding: "12px",
        borderRadius: "8px",
        backgroundColor: "#fef2f2",
        color: "#b91c1c",
        marginBottom: "16px"
    },
    success: {
        padding: "12px",
        borderRadius: "8px",
        backgroundColor: "#f0fdf4",
        color: "#166534",
        marginBottom: "16px"
    }
};

function formatDate(value) {
    if (!value) return "Not specified";

    const date = new Date(value);

    return Number.isNaN(date.getTime())
        ? value
        : date.toLocaleString();
}

function PriorityBadge({ priority }) {
    const colors = {
        LOW: ["#dcfce7", "#166534"],
        MEDIUM: ["#dbeafe", "#1d4ed8"],
        HIGH: ["#fef3c7", "#92400e"],
        CRITICAL: ["#fee2e2", "#b91c1c"]
    };

    const [backgroundColor, color] =
    colors[priority] || ["#f1f5f9", "#475569"];

    return (
        <span style={{
            backgroundColor,
            color,
            padding: "5px 10px",
            borderRadius: "6px",
            fontSize: "12px",
            fontWeight: "bold"
        }}>
            {priority || "UNSPECIFIED"}
        </span>
    );
}

function TextList({ title, items }) {
    return (
        <section style={styles.card}>
            <h3>{title}</h3>

            {items?.length ? (
                <ul style={{ paddingLeft: "22px" }}>
                    {items.map((item, index) => (
                        <li
                            key={index}
                            style={{ marginBottom: "10px" }}
                        >
                            {item}
                        </li>
                    ))}
                </ul>
            ) : (
                <p style={styles.muted}>
                    No items identified.
                </p>
            )}
        </section>
    );
}

function buildReportText(report) {
    const lines = [
        "DEVAI HUB — AI MEETING REPORT",
        "",
        `Meeting: ${report.meetingTitle}`,
        `Project ID: ${report.projectId}`,
        `Meeting ID: ${report.meetingId}`,
        `Analyzed At: ${formatDate(report.analyzedAt)}`,
        "",
        "MEETING SUMMARY",
        report.summary || "",
        ""
    ];

    const addList = (title, items) => {
        lines.push(title);

        if (items?.length) {
            items.forEach((item, index) => {
                lines.push(`${index + 1}. ${item}`);
            });
        } else {
            lines.push("No items identified.");
        }

        lines.push("");
    };

    addList("DISCUSSION POINTS", report.discussionPoints);
    addList("CONFIRMED DECISIONS", report.decisions);

    lines.push("ACTION ITEMS");

    if (!report.actionItems?.length) {
        lines.push("No action items identified.");
    }

    report.actionItems?.forEach((item, index) => {
        lines.push(
            `${index + 1}. ${item.title}`,
            `Description: ${item.description}`,
            `Owner: ${item.owner || "Unassigned"}`,
            `Priority: ${item.priority}`,
            `Due Date: ${item.dueDate || "Not specified"}`,
            ""
        );
    });

    lines.push("", "SUGGESTED TASKS");

    if (!report.suggestedTasks?.length) {
        lines.push("No tasks suggested.");
    }

    report.suggestedTasks?.forEach((task, index) => {
        lines.push(
            `${index + 1}. ${task.title}`,
            `Description: ${task.description}`,
            `Priority: ${task.priority}`,
            `Assignee ID: ${task.suggestedAssigneeId ?? "Unassigned"}`,
            `Due Date: ${task.dueDate || "Not specified"}`,
            "Acceptance Criteria:"
        );

        task.acceptanceCriteria?.forEach(criterion => {
            lines.push(`- ${criterion}`);
        });

        lines.push("");
    });

    addList("RISKS", report.risks);
    addList(
        "FOLLOW-UP RECOMMENDATIONS",
        report.followUpRecommendations
    );
    addList("LIMITATIONS", report.limitations);

    return lines.join("\n");
}

function AIMeetingAssistant({ projectId }) {
    const [meetings, setMeetings] = useState([]);

    const { params, updateParams } =
        useQueryNavigation();

    const requestedMeetingId =
        readIdParam(params, "meetingId");

    const invalidMeetingId =
        params.has("meetingId") &&
        requestedMeetingId === null;

    const [meetingsError, setMeetingsError] =
        useState("");

    const [transcript, setTranscript] = useState("");
    const [savedTranscript, setSavedTranscript] = useState("");
    const [instructions, setInstructions] = useState("");

    const [report, setReport] = useState(null);
    const [transcriptInfo, setTranscriptInfo] = useState(null);

    const [loadingMeetings, setLoadingMeetings] = useState(true);
    const [loadingMeeting, setLoadingMeeting] = useState(false);
    const [saving, setSaving] = useState(false);
    const [analyzing, setAnalyzing] = useState(false);
    const [refreshingReport, setRefreshingReport] = useState(false);

    const [error, setError] = useState("");
    const [message, setMessage] = useState("");

    const requestRef = useRef(null);

    const busy =
        loadingMeeting ||
        saving ||
        analyzing ||
        refreshingReport;

    const hasUnsavedChanges =
        transcript !== savedTranscript;

    useEffect(() => {

        if (!hasUnsavedChanges) return;

        const handleBeforeUnload = (event) => {

            event.preventDefault();

            event.returnValue = "";
        };

        window.addEventListener(
            "beforeunload",
            handleBeforeUnload
        );

        return () => {

            window.removeEventListener(
                "beforeunload",
                handleBeforeUnload
            );
        };

    }, [hasUnsavedChanges]);


    const selectedMeeting =
        !loadingMeetings &&
        !meetingsError &&
        requestedMeetingId !== null

            ? meetings.find(
                meeting =>
                    Number(meeting.id) === requestedMeetingId
            )

            : undefined;

    const meetingId = selectedMeeting
        ? String(selectedMeeting.id)
        : "";
    const meetingContextUnavailable =
        params.has("meetingId") &&
        (
            invalidMeetingId ||
            loadingMeetings ||
            !!meetingsError ||
            !selectedMeeting
        );
    const baseEndpoint =
        `/api/projects/${projectId}/meetings/${meetingId}/ai`;

    // Load meetings belonging to the selected project.

    useEffect(() => {

        const controller = new AbortController();

        const loadMeetings = async () => {

            setLoadingMeetings(true);
            setMeetingsError("");
            setMeetings([]);

            try {

                const data = await apiRequest(
                    `/api/projects/${projectId}/meetings`,
                    { signal: controller.signal }
                );

                if (!Array.isArray(data)) {
                    throw new Error(
                        "Invalid meeting list received."
                    );
                }

                if (!controller.signal.aborted) {
                    setMeetings(data);
                }

            } catch (err) {

                if (!controller.signal.aborted) {

                    setMeetingsError(
                        err.message ||
                        "Unable to load project meetings."
                    );

                    setMeetings([]);
                }

            } finally {

                if (!controller.signal.aborted) {
                    setLoadingMeetings(false);
                }
            }
        };

        loadMeetings();

        return () => controller.abort();

    }, [projectId]);


    // Load transcript and saved report for the selected meeting.
    useEffect(() => {
        setTranscript("");
        setSavedTranscript("");
        setInstructions("");
        setReport(null);
        setTranscriptInfo(null);
        setError("");
        setMessage("");

        if (!meetingId) {
            setLoadingMeeting(false);
            return;
        }

        const controller = new AbortController();

        const loadMeetingData = async () => {
            setLoadingMeeting(true);

            try {
                let data;

                try {
                    data = await apiRequest(
                        `${baseEndpoint}/transcript`,
                        { signal: controller.signal }
                    );
                } catch (err) {
                    if (err.status === 404) return;
                    throw err;
                }

                if (controller.signal.aborted) return;

                const text = data.transcript || "";

                setTranscript(text);
                setSavedTranscript(text);
                setTranscriptInfo(data);

                if (data.reportAvailable) {
                    const savedReport = await apiRequest(
                        `${baseEndpoint}/report`,
                        { signal: controller.signal }
                    );

                    if (!controller.signal.aborted) {
                        setReport(savedReport);
                    }
                }
            } catch (err) {
                if (!controller.signal.aborted) {
                    setError(err.message);
                }
            } finally {
                if (!controller.signal.aborted) {
                    setLoadingMeeting(false);
                }
            }
        };

        loadMeetingData();

        return () => controller.abort();
    }, [baseEndpoint, meetingId]);

    // Cancel pending operations when leaving this page.

    useLayoutEffect(() => {

        setTranscript("");
        setSavedTranscript("");
        setInstructions("");

        setReport(null);
        setTranscriptInfo(null);

        setError("");
        setMessage("");

        setSaving(false);
        setAnalyzing(false);
        setRefreshingReport(false);

        setLoadingMeeting(Boolean(meetingId));

        return () => {

            const controller = requestRef.current;

            requestRef.current = null;

            controller?.abort();
        };

    }, [
        projectId,
        meetingId,
        requestedMeetingId,
        invalidMeetingId
    ]);



    const handleMeetingChange = event => {

        if (busy || requestRef.current) {
            return;
        }

        const nextMeetingId = event.target.value;

        if (
            nextMeetingId === meetingId &&
            !invalidMeetingId &&
            (
                nextMeetingId !== "" ||
                !params.has("meetingId")
            )
        ) {
            return;
        }

        if (
            hasUnsavedChanges &&
            !window.confirm(
                "Discard unsaved transcript changes?"
            )
        ) {
            return;
        }

        updateParams({
            meetingId: nextMeetingId || null
        });
    };


    const handleSaveTranscript = async () => {
        if (!meetingId || busy || requestRef.current) return;

        if (!transcript.trim()) {
            setError("Meeting transcript is required.");
            return;
        }

        if (transcript.length > MAX_TRANSCRIPT) {
            setError("Transcript exceeds 30000 characters.");
            return;
        }

        const controller = new AbortController();
        requestRef.current = controller;

        setSaving(true);
        setError("");
        setMessage("");

        try {
            const data = await apiRequest(
                `${baseEndpoint}/transcript`,
                {
                    method: "PUT",
                    body: JSON.stringify({ transcript }),
                    signal: controller.signal
                }
            );

            if (
                requestRef.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }

            const text = data.transcript ?? transcript;

            setTranscript(text);
            setSavedTranscript(text);
            setTranscriptInfo(data);

            if (!data.reportAvailable) {
                setReport(null);
            }

            setMessage("Meeting transcript saved successfully.");
        } catch (err) {

            if (
                requestRef.current === controller &&
                !controller.signal.aborted
            ) {
                setError(err.message);
            }
        } finally {

            if (requestRef.current === controller) {

                requestRef.current = null;

                setSaving(false);
            }
        }
    };

    const handleAnalyze = async () => {
        if (!meetingId || busy || requestRef.current) return;

        if (!savedTranscript.trim()) {
            setError("Save a meeting transcript before analysis.");
            return;
        }

        if (hasUnsavedChanges) {
            setError("Save your transcript changes before analysis.");
            return;
        }

        if (instructions.length > MAX_INSTRUCTIONS) {
            setError("Instructions exceed 3000 characters.");
            return;
        }

        const controller = new AbortController();
        requestRef.current = controller;

        setAnalyzing(true);
        setError("");
        setMessage("");

        try {
            const data = await apiRequest(
                `${baseEndpoint}/analyze`,
                {
                    method: "POST",
                    body: JSON.stringify({
                        instructions: instructions.trim()
                    }),
                    timeoutMs: 180000,
                    signal: controller.signal
                }
            );

            if (
                requestRef.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }

            setReport(data);

            setTranscriptInfo(previous => ({
                ...previous,
                reportAvailable: true,
                analyzedAt: data.analyzedAt
            }));

            setMessage(
                "AI meeting report generated and saved successfully."
            );
        } catch (err) {
            if (requestRef.current !== controller) {
                return;
            }
            if (err.name === "AbortError") {
                setMessage(
                    "Stopped waiting for analysis. " +
                    "The server may still finish the report. " +
                    "Use Refresh Saved Report to check."
                );
            } else {
                setError(err.message);
            }
        } finally {

            if (requestRef.current === controller) {

                requestRef.current = null;

                setAnalyzing(false);
            }
        }
    };

    const handleRefreshReport = async () => {
        if (!meetingId || busy || requestRef.current) return;

        const controller = new AbortController();
        requestRef.current = controller;

        setRefreshingReport(true);
        setError("");
        setMessage("");

        try {
            const data = await apiRequest(
                `${baseEndpoint}/report`,
                { signal: controller.signal }
            );

            if (
                requestRef.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }

            setReport(data);

            setTranscriptInfo(previous => ({
                ...previous,
                reportAvailable: true,
                analyzedAt: data.analyzedAt
            }));

            setMessage("Saved meeting report retrieved.");
        } catch (err) {

            if (
                requestRef.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }

            if (err.status === 404) {
                setReport(null);
                setMessage("No saved report is available.");
            } else {
                setError(err.message);
            }
        } finally {

            if (requestRef.current === controller) {

                requestRef.current = null;

                setRefreshingReport(false);
            }
        }
    };

    const handleCopyReport = async () => {
        if (!report) return;

        setError("");
        setMessage("");

        try {
            await navigator.clipboard.writeText(
                buildReportText(report)
            );

            setMessage("Meeting report copied successfully.");
        } catch {
            setError("Unable to copy the meeting report.");
        }
    };

    const handleDownloadReport = () => {
        if (!report) return;

        const blob = new Blob(
            [buildReportText(report)],
            { type: "text/plain;charset=utf-8" }
        );

        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");

        link.href = url;
        link.download =
            `DevAI-Hub-Meeting-${report.meetingId}-Report.txt`;

        document.body.appendChild(link);
        link.click();
        link.remove();

        setTimeout(() => URL.revokeObjectURL(url), 1000);
    };

    return (
        <div style={styles.container}>
            <h2>AI Meeting Assistant</h2>

            <p style={{ color: "#64748b" }}>
                Transform meeting transcripts into structured
                summaries, decisions, action items and development
                recommendations.
            </p>

            {error && (
                <div role="alert" style={styles.error}>
                    {error}
                </div>
            )}

            {message && (
                <div role="status" style={styles.success}>
                    {message}
                </div>
            )}

            <section style={styles.card}>
                <h3>Select Meeting</h3>

                {loadingMeetings ? (
                    <p>Loading project meetings...</p>
                ) : meetingsError ? (
                    <div role="alert" style={styles.error}>
                        {meetingsError}
                    </div>
                ) : meetings.length === 0 ? (
                    <p style={styles.muted}>
                        No meetings available. Create a meeting
                        from the Meetings section first.
                    </p>
                ) : (
                    <select
                        aria-label="Select meeting"
                        value={meetingId}
                        onChange={handleMeetingChange}
                        disabled={busy}
                        style={styles.input}
                    >
                        <option value="">Select a meeting</option>

                        {meetings.map(meeting => (
                            <option
                                key={meeting.id}
                                value={String(meeting.id)}
                            >
                                {meeting.title} — {meeting.status}
                                {" "} (#{meeting.id})
                            </option>
                        ))}
                    </select>
                )}

                {params.has("meetingId") && (

                    <div style={{ marginTop: "12px" }}>

                        {invalidMeetingId ? (

                            <div role="alert" style={styles.error}>
                                Invalid meeting ID.
                            </div>

                        ) : loadingMeetings ? (

                            <p style={styles.muted}>
                                Restoring selected meeting...
                            </p>

                        ) : meetingsError ? (

                            <p style={styles.muted}>
                                The requested meeting could not be verified.
                            </p>

                        ) : !selectedMeeting ? (

                            <div role="alert" style={styles.error}>
                                The requested meeting is unavailable
                                or you do not have access to it.
                            </div>

                        ) : null}

                        {meetingContextUnavailable && (

                            <button
                                type="button"
                                disabled={busy}
                                onClick={() =>
                                    updateParams({ meetingId: null })
                                }
                                style={{ marginTop: "8px" }}
                            >
                                Clear Meeting Selection
                            </button>

                        )}

                    </div>

                )}

                {selectedMeeting && (
                    <div style={{ marginTop: "16px" }}>
                        <strong>{selectedMeeting.title}</strong>

                        <p style={styles.muted}>
                            Status: {selectedMeeting.status}
                            {" | "}
                            Meeting ID: {selectedMeeting.id}
                        </p>

                        <p style={styles.muted}>
                            Scheduled: {
                            formatDate(selectedMeeting.scheduledAt)
                        }
                        </p>
                    </div>
                )}
            </section>

            {loadingMeeting && <p>Loading meeting data...</p>}

            {meetingId && !loadingMeeting && (
                <>
                    <section style={styles.card}>
                        <h3>Meeting Transcript</h3>

                        <p style={styles.muted}>
                            Paste meeting notes or a transcript.
                            Include speaker names, decisions and
                            deadlines where available.
                            Only submit content you are authorized
                            to share with the AI provider.
                        </p>

                        <textarea
                            aria-label="Meeting transcript"
                            rows={12}
                            maxLength={MAX_TRANSCRIPT}
                            value={transcript}
                            disabled={busy}
                            onChange={event =>
                                setTranscript(event.target.value)
                            }
                            placeholder="Paste the meeting transcript here..."
                            style={{
                                ...styles.input,
                                resize: "vertical",
                                lineHeight: "1.6"
                            }}
                        />

                        <p style={{
                            ...styles.muted,
                            textAlign: "right"
                        }}>
                            {transcript.length} / {MAX_TRANSCRIPT}
                            {" characters"}
                        </p>

                        {hasUnsavedChanges && (
                            <p style={{ color: "#b45309" }}>
                                You have unsaved transcript changes.
                            </p>
                        )}

                        {transcriptInfo?.updatedAt && (
                            <p style={styles.muted}>
                                Last saved: {
                                formatDate(transcriptInfo.updatedAt)
                            }
                            </p>
                        )}

                        <button
                            type="button"
                            style={styles.primaryButton}
                            disabled={
                                busy ||
                                !transcript.trim() ||
                                !hasUnsavedChanges
                            }
                            onClick={handleSaveTranscript}
                        >
                            {saving
                                ? "Saving..."
                                : "Save Transcript"}
                        </button>
                    </section>

                    <section style={styles.card}>
                        <h3>AI Meeting Analysis</h3>

                        <label htmlFor="meetingInstructions">
                            Additional Instructions (Optional)
                        </label>

                        <textarea
                            id="meetingInstructions"
                            rows={4}
                            value={instructions}
                            maxLength={MAX_INSTRUCTIONS}
                            disabled={busy}
                            onChange={event =>
                                setInstructions(event.target.value)
                            }
                            placeholder="Focus on decisions, deadlines, risks or development tasks..."
                            style={{
                                ...styles.input,
                                resize: "vertical"
                            }}
                        />

                        <p style={{
                            ...styles.muted,
                            textAlign: "right"
                        }}>
                            {instructions.length} / {MAX_INSTRUCTIONS}
                            {" characters"}
                        </p>

                        <div style={styles.actions}>
                            <button
                                type="button"
                                onClick={handleAnalyze}
                                disabled={
                                    busy ||
                                    !savedTranscript.trim() ||
                                    hasUnsavedChanges
                                }
                                style={styles.primaryButton}
                            >
                                {analyzing
                                    ? "Analyzing Meeting..."
                                    : report
                                        ? "Regenerate AI Report"
                                        : "Generate AI Report"}
                            </button>

                            {analyzing && (
                                <button
                                    type="button"
                                    style={styles.button}
                                    onClick={() =>
                                        requestRef.current?.abort()
                                    }
                                >
                                    Cancel
                                </button>
                            )}

                            <button
                                type="button"
                                style={styles.button}
                                disabled={busy}
                                onClick={handleRefreshReport}
                            >
                                {refreshingReport
                                    ? "Refreshing..."
                                    : "Refresh Saved Report"}
                            </button>
                        </div>

                        {analyzing && (
                            <p role="status" style={styles.muted}>
                                AI is analyzing your meeting transcript.
                                This may take a few moments.
                            </p>
                        )}

                        {!savedTranscript.trim() && (
                            <p style={styles.muted}>
                                Save a transcript to enable AI analysis.
                            </p>
                        )}
                    </section>

                    {!report && !analyzing && (
                        <section style={styles.card}>
                            <h3>Meeting Report</h3>
                            <p style={styles.muted}>
                                No meeting report is currently displayed.
                            </p>
                        </section>
                    )}
                </>
            )}

            {report && (
                <>
                    <section style={styles.card}>
                        <h2>AI Meeting Report</h2>

                        <strong>{report.meetingTitle}</strong>

                        <p style={styles.muted}>
                            Analyzed at: {
                            formatDate(report.analyzedAt)
                        }
                        </p>

                        <p style={styles.muted}>
                            AI-generated recommendations require
                            human review. Suggested tasks are not
                            automatically created.
                        </p>

                        {hasUnsavedChanges && (
                            <p style={{ color: "#b45309" }}>
                                This report does not include your
                                unsaved transcript changes.
                            </p>
                        )}

                        <div style={{
                            display: "grid",
                            gridTemplateColumns:
                                "repeat(auto-fit, minmax(140px, 1fr))",
                            gap: "12px",
                            marginTop: "20px"
                        }}>
                            {[
                                ["Decisions", report.decisions?.length],
                                ["Action Items", report.actionItems?.length],
                                ["Suggested Tasks", report.suggestedTasks?.length],
                                ["Risks", report.risks?.length]
                            ].map(([label, count]) => (
                                <div
                                    key={label}
                                    style={{
                                        padding: "16px",
                                        backgroundColor: "#f8fafc",
                                        border: "1px solid #e2e8f0",
                                        borderRadius: "8px"
                                    }}
                                >
                                    <div style={{
                                        fontSize: "28px",
                                        fontWeight: "bold",
                                        color: "#2563eb"
                                    }}>
                                        {count ?? 0}
                                    </div>

                                    <div style={styles.muted}>
                                        {label}
                                    </div>
                                </div>
                            ))}
                        </div>

                        <div style={styles.actions}>
                            <button
                                style={styles.button}
                                onClick={handleCopyReport}
                            >
                                Copy Report
                            </button>

                            <button
                                style={styles.primaryButton}
                                onClick={handleDownloadReport}
                            >
                                Download Report
                            </button>
                        </div>
                    </section>

                    <section style={styles.card}>
                        <h3>Meeting Summary</h3>

                        <p style={{
                            lineHeight: "1.8",
                            whiteSpace: "pre-wrap"
                        }}>
                            {report.summary}
                        </p>
                    </section>

                    <TextList
                        title="Discussion Points"
                        items={report.discussionPoints}
                    />

                    <TextList
                        title="Confirmed Decisions"
                        items={report.decisions}
                    />

                    <section style={styles.card}>
                        <h3>Action Items</h3>

                        {!report.actionItems?.length && (
                            <p style={styles.muted}>
                                No action items identified.
                            </p>
                        )}

                        {report.actionItems?.map((item, index) => (
                            <div
                                key={index}
                                style={{
                                    ...styles.card,
                                    backgroundColor: "#f8fafc"
                                }}
                            >
                                <div style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    alignItems: "flex-start",
                                    gap: "12px",
                                    flexWrap: "wrap"
                                }}>
                                    <strong>{item.title}</strong>

                                    <PriorityBadge
                                        priority={item.priority}
                                    />
                                </div>

                                <p>{item.description}</p>

                                <p>
                                    <strong>Owner: </strong>
                                    {item.owner || "Unassigned"}
                                </p>

                                <p>
                                    <strong>Due Date: </strong>
                                    {item.dueDate || "Not specified"}
                                </p>
                            </div>
                        ))}
                    </section>

                    <section style={styles.card}>
                        <h3>Suggested Development Tasks</h3>

                        {!report.suggestedTasks?.length && (
                            <p style={styles.muted}>
                                No development tasks suggested.
                            </p>
                        )}

                        {report.suggestedTasks?.map((task, index) => (
                            <div
                                key={index}
                                style={{
                                    ...styles.card,
                                    backgroundColor: "#f8fafc"
                                }}
                            >
                                <div style={{
                                    display: "flex",
                                    justifyContent: "space-between",
                                    gap: "12px",
                                    flexWrap: "wrap"
                                }}>
                                    <strong>{task.title}</strong>

                                    <PriorityBadge
                                        priority={task.priority}
                                    />
                                </div>

                                <p>{task.description}</p>

                                <p>
                                    <strong>Suggested Assignee: </strong>
                                    {task.suggestedAssigneeId == null
                                        ? "Unassigned"
                                        : `User #${task.suggestedAssigneeId}`}
                                </p>

                                <p>
                                    <strong>Due Date: </strong>
                                    {task.dueDate || "Not specified"}
                                </p>

                                <strong>Acceptance Criteria</strong>

                                {task.acceptanceCriteria?.length ? (
                                    <ul>
                                        {task.acceptanceCriteria.map(
                                            (criterion, i) => (
                                                <li key={i}>
                                                    {criterion}
                                                </li>
                                            )
                                        )}
                                    </ul>
                                ) : (
                                    <p style={styles.muted}>
                                        No acceptance criteria provided.
                                    </p>
                                )}
                            </div>
                        ))}
                    </section>

                    <TextList
                        title="Identified Risks"
                        items={report.risks}
                    />

                    <TextList
                        title="Follow-up Recommendations"
                        items={report.followUpRecommendations}
                    />

                    <TextList
                        title="Analysis Limitations"
                        items={report.limitations}
                    />
                </>
            )}
        </div>
    );
}

export default AIMeetingAssistant;
