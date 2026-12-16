import { useEffect, useRef, useState } from "react";
import { apiRequest } from "../api/api";
import {
    useQueryNavigation,
    readEnumParam,
    readIdParam
} from "../routes/queryParams";

function AIAssistant() {

    const { params, updateParams } =
        useQueryNavigation();

    const mode = readEnumParam(
        params,
        "mode",
        [
            "chat",
            "code",
            "debug",
            "explain",
            "review",
            "modify",
            "patch",
            "docs"
        ],
        "chat"
    );
    const [message, setMessage] = useState("");
    const [code, setCode] = useState("");
    const reviewInputType = readEnumParam(
        params,
        "reviewType",
        [
            "code",
            "file",
            "multiple",
            "archive"
        ],
        "code"
    );
    const [reviewFiles, setReviewFiles] = useState([]);
    const [reviewResult, setReviewResult] = useState(null);
    const [copiedReviewFinding, setCopiedReviewFinding] =
        useState(null);

    const [reviewCopyError, setReviewCopyError] =
        useState("");
    const [reviewSeverityFilter, setReviewSeverityFilter] =
        useState("ALL");

    const [reviewCategoryFilter, setReviewCategoryFilter] =
        useState("ALL");
    const [modificationInstructions, setModificationInstructions] = useState("");
    const [errorDetails, setErrorDetails] = useState("");
    const language = readEnumParam(
        params,
        "language",
        [
            "Java",
            "Python",
            "JavaScript",
            "TypeScript",
            "C",
            "C++",
            "SQL",
            "HTML",
            "CSS"
        ],
        "Java"
    );
    const explanationLevel = readEnumParam(
        params,
        "level",
        [
            "Beginner",
            "Intermediate",
            "Advanced"
        ],
        "Beginner"
    );
    const [messages, setMessages] = useState([]);
    const [projects, setProjects] = useState([]);
    const [projectsLoading, setProjectsLoading] = useState(true);
    const [projectsError, setProjectsError] = useState("");

    const requestedProjectId = readIdParam(
        params,
        "projectId"
    );

    const invalidProjectId =
        params.has("projectId") &&
        requestedProjectId === null;

    const selectedProjectId =
        !projectsLoading &&
        !projectsError &&
        requestedProjectId !== null &&
        projects.some(
            project =>
                Number(project.id) === requestedProjectId
        )
            ? String(requestedProjectId)
            : "";

    const projectContextUnavailable =
        params.has("projectId") &&
        (
            invalidProjectId ||
            projectsLoading ||
            !!projectsError ||
            selectedProjectId === ""
        );

    const [loading, setLoading] = useState(false);
    const [error, setError] = useState("");
    const [copiedMessage, setCopiedMessage] = useState(null);
    const requestInProgress = useRef(false);
    const lastFailedRequest = useRef(null);
    const activeRequestController = useRef(null);

    // Load only projects the authenticated user can access. The backend
    // validates project membership again when projectId is sent to the AI API.
    useEffect(() => {
        setReviewFiles([]);
    }, [reviewInputType]);

    useEffect(() => {

        activeRequestController.current?.abort();
        activeRequestController.current = null;

        requestInProgress.current = false;
        lastFailedRequest.current = null;

        setLoading(false);
        setReviewResult(null);
        setReviewFiles([]);
        setMessages([]);
        setError("");
        setCopiedMessage(null);

        setMessage("");
        setCode("");
        setErrorDetails("");
        setModificationInstructions("");

        setCopiedReviewFinding(null);
        setReviewCopyError("");
        setReviewSeverityFilter("ALL");
        setReviewCategoryFilter("ALL");

    }, [
        requestedProjectId,
        invalidProjectId,
        selectedProjectId
    ]);


    useEffect(() => {
        let cancelled = false;

        const loadProjects = async () => {
            setProjectsLoading(true);
            setProjectsError("");

            try {
                const data = await apiRequest("/api/projects");
                if (!cancelled) {
                    setProjects(Array.isArray(data) ? data : []);
                }
            } catch (loadError) {
                if (!cancelled) {
                    setProjectsError(
                        loadError?.message || "Could not load your projects."
                    );
                }
            } finally {
                if (!cancelled) {
                    setProjectsLoading(false);
                }
            }
        };

        loadProjects();

        return () => {
            cancelled = true;
        };
    }, []);

    // Bound user input and the final request while preserving recent context.
    const MAX_USER_INPUT_CHARS = 12000;
    const MAX_REQUEST_PROMPT_CHARS = 18000;

    const renderCharacterCounter = (currentLength, limit, label = "Characters") => {
        const remaining = Math.max(0, limit - currentLength);
        const isNearLimit = currentLength >= limit * 0.9;
        const isOverLimit = currentLength > limit;

        return (
            <div
                aria-live="polite"
                style={{
                    marginTop: "6px",
                    marginBottom: "12px",
                    textAlign: "right",
                    fontSize: "12px",
                    color: isOverLimit ? "#b42318" : isNearLimit ? "#9a6700" : "#666",
                }}
            >
                {label}: {currentLength.toLocaleString()} / {limit.toLocaleString()} characters
                {isOverLimit
                    ? " — limit exceeded"
                    : isNearLimit
                        ? ` — ${remaining.toLocaleString()} remaining`
                        : ""}
            </div>
        );
    };

    const handleCopy = async (text, index) => {
        try {
            await navigator.clipboard.writeText(text);

            setCopiedMessage(index);

            setTimeout(() => {
                setCopiedMessage(null);
            }, 2000);
        } catch (err) {
            console.error("Failed to copy response:", err);
        }
    };

    const handleCancelRequest = () => {
        if (activeRequestController.current) {
            activeRequestController.current.abort();
        }
    };

    const REVIEW_EXTENSIONS = "java,js,jsx,ts,tsx,py,html,css,json,xml,sql,php,go,rs,cpp,c,h,cs,kt,swift,rb,yml,yaml,md".split(",");
    const MB = 1024 * 1024;

    const validateReviewFiles = (files) => {
        if (!files.length) return "Please select a file to review.";
        if (files.length > (reviewInputType === "multiple" ? 20 : 1)) return "Too many files selected.";
        if (files.reduce((sum, file) => sum + file.size, 0) > 10 * MB) return "Combined file size must not exceed 10 MB.";
        for (const file of files) {
            if (!file.size) return `Empty file: ${file.name}`;
            if (file.size > (reviewInputType === "archive" ? 10 : 1) * MB) return `File too large: ${file.name}`;
            const extension = file.name.slice(file.name.lastIndexOf(".") + 1).toLowerCase();
            if (file.name.lastIndexOf(".") <= 0 || !(reviewInputType === "archive" ? extension === "zip" : REVIEW_EXTENSIONS.includes(extension))) return `Unsupported file type: ${file.name}`;
        }
        return "";
    };

    const handleReviewFileSelection = (event) => {
        const files = Array.from(event.target.files || []);
        event.target.value = "";
        if (!files.length) return;
        const problem = validateReviewFiles(files);
        if (problem) { setError(problem); return; }
        setReviewFiles(files);
        setError("");
    };

    const handleCodeReview = async () => {

        if (requestInProgress.current || loading) return;

        if (projectContextUnavailable) {
            setError(
                "Select an accessible project or clear the invalid project context."
            );
            return;
        }

        lastFailedRequest.current = null;
        const problem = reviewInputType === "code"
            ? (!code.trim() ? "Please paste source code to review." : code.length > 100000 ? "Source code cannot exceed 100,000 characters." : "")
            : validateReviewFiles(reviewFiles);
        if (problem) { setError(problem); return; }
        requestInProgress.current = true;
        setLoading(true);
        setError("");
        setReviewResult(null);
        const controller = new AbortController();
        activeRequestController.current = controller;
        const started = performance.now();
        try {
            let data;
            if (reviewInputType === "code") {
                data = await apiRequest("/api/ai/reviews/code", {
                    method: "POST", signal: controller.signal, timeoutMs: 120000,
                    body: JSON.stringify({ sourceCode: code, fileName: "PastedCode", language,
                        projectId: selectedProjectId ? Number(selectedProjectId) : null })
                });
            } else {
                const formData = new FormData();
                reviewFiles.forEach(file => formData.append(reviewInputType === "multiple" ? "files" : "file", file));
                if (selectedProjectId) formData.append("projectId", selectedProjectId);
                const endpoint = { file: "files", multiple: "multiple", archive: "archive" }[reviewInputType];
                data = await apiRequest(`/api/ai/reviews/${endpoint}`, {
                    method: "POST", signal: controller.signal,
                    timeoutMs: reviewInputType === "file" ? 180000 : 900000, body: formData
                });
            }
            if (
                activeRequestController.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }

            setReviewResult(data);
            setCopiedReviewFinding(null);
            setReviewCopyError("");
            setReviewSeverityFilter("ALL");
            setReviewCategoryFilter("ALL");
            setMessages(previous => [...previous,
                { role: "user", mode: "review", content: reviewInputType === "code" ? `Code review: pasted ${language} code` : `Code review: ${reviewFiles.map(file => file.name).join(", ")}` },
                { role: "assistant", mode: "review", content: data.overallAssessment || "Code review completed.", responseTimeMs: Math.round(performance.now() - started) }
            ]);
            if (reviewInputType === "code") setCode("");
            setReviewFiles([]);
        } catch (reviewError) {
            if (activeRequestController.current !== controller) {
                return;
            }
            setError(reviewError?.name === "AbortError" ? "Code review cancelled. Submit again to retry." : reviewError?.message || "Code review failed. Submit again to retry.");
        } finally {
            if (activeRequestController.current === controller) {
                activeRequestController.current = null;
                requestInProgress.current = false;
                setLoading(false);
            }
        }
    };

    const handleSubmit = async (event) => {
        event.preventDefault();
        if (projectContextUnavailable) {
            setError(
                "Select an accessible project or clear the invalid project context."
            );
            return;
        }
        if (requestInProgress.current || loading) {
            return;
        }

        // A new submission supersedes any previous retry target.
        lastFailedRequest.current = null;

        let userMessage = "";
        let prompt = "";

        if (mode === "debug") {
            if (!code.trim() || !errorDetails.trim()) {
                return;
            }

            if (code.trim().length + errorDetails.trim().length > MAX_USER_INPUT_CHARS) {
                setError(
                    `Your code and error details exceed the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten the input and try again.`
                );
                return;
            }

            userMessage = `Debug this ${language} code.\n\nCode:\n${code.trim()}\n\nError / Problem:\n${errorDetails.trim()}`;

            prompt = `You are an expert software debugging assistant.

Analyze the following ${language} code and the reported error/problem.

CODE:
${code.trim()}

ERROR / PROBLEM:
${errorDetails.trim()}

Please provide your response in this structure:

1. Problem
Clearly identify what is wrong.

2. Root Cause
Explain why the problem occurs.

3. Corrected Code
Provide the complete corrected code.

4. Explanation
Explain the important changes made.

5. Recommendations
Mention any additional improvements or precautions.

Do not omit necessary imports or surrounding code when providing the corrected version.`;
        } else if (mode === "explain") {
            if (!code.trim()) {
                return;
            }

            if (code.trim().length > MAX_USER_INPUT_CHARS) {
                setError(
                    `Your code exceeds the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten the code and try again.`
                );
                return;
            }

            userMessage = `Explain this ${language} code at a ${explanationLevel.toLowerCase()} level.\n\nCode:\n${code.trim()}`;

            prompt = `You are an expert software development teacher.

Explain the following ${language} code at a ${explanationLevel.toLowerCase()} level.

CODE:
${code.trim()}

Please provide your response in this structure:

1. Overview
Give a concise description of what the code does.

2. How It Works
Explain the overall flow of the code.

3. Important Parts
Identify and explain the important classes, methods, functions, variables, components, or queries.

4. Step-by-Step Explanation
Walk through the code in a logical order.

5. Potential Improvements
Mention useful improvements, best practices, or possible issues if applicable.

Keep the explanation appropriate for the selected ${explanationLevel.toLowerCase()} level.`;
        } else if (mode === "review") {
            if (!code.trim()) {
                return;
            }

            if (code.trim().length > MAX_USER_INPUT_CHARS) {
                setError(
                    `Your code exceeds the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten the code and try again.`
                );
                return;
            }

            userMessage = `Review this ${language} code.\n\nCode:\n${code.trim()}`;

            prompt = `You are a senior software engineer performing a professional code review.

Review the following ${language} code:

CODE:
${code.trim()}

Analyze the code carefully and provide a structured review.

Please provide your response in this structure:

1. Overall Assessment
Give a concise assessment of the code quality.

2. Bugs and Correctness
Identify bugs, logical problems, edge cases, or incorrect behavior.

3. Security
Identify security vulnerabilities or unsafe practices where applicable.

4. Performance
Identify unnecessary operations, inefficient logic, or scalability concerns.

5. Code Quality
Review readability, naming, structure, duplication, and maintainability.

6. Best Practices
Identify relevant language/framework best practices that could improve the code.

7. Suggested Improvements
Provide specific recommendations.

8. Improved Code
If meaningful improvements are possible, provide a corrected or improved version of the code.

Do not invent problems that are not supported by the provided code. Clearly distinguish confirmed issues from optional improvements.`;
        } else if (mode === "patch") {
            const trimmedCode = code.trim();
            const trimmedInstructions = modificationInstructions.trim();

            if (!trimmedCode || !trimmedInstructions) {
                setError("Please provide the existing code and describe the changes for the patch.");
                return;
            }

            if (trimmedCode.length + trimmedInstructions.length > MAX_USER_INPUT_CHARS) {
                setError(`Your code and instructions exceed the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten them and try again.`);
                return;
            }

            userMessage = `Generate a patch for this ${language} code.\n\nCode:\n${trimmedCode}\n\nRequested changes:\n${trimmedInstructions}`;
            prompt = `You are an expert software engineer. Generate a precise unified diff patch for the supplied ${language} code and requested changes.\n\nEXISTING CODE:\n${trimmedCode}\n\nREQUESTED CHANGES:\n${trimmedInstructions}\n\nRequirements:\n1. Start with a concise summary of the intended change.\n2. Provide a unified diff in a fenced diff code block. Use clear file names such as a/before.${language.toLowerCase().replace(/[^a-z0-9]/g, '')} and b/after.${language.toLowerCase().replace(/[^a-z0-9]/g, '')} when no filename is supplied.\n3. Ensure added and removed lines correspond to the provided code; do not invent unrelated surrounding code.\n4. Explain the important hunks after the patch.\n5. List risks, assumptions, and suggested tests.\n6. Do not claim the patch has been applied or tested. If a reliable patch cannot be formed from the provided snippet, explain what additional context is needed.`;
        } else if (mode === "docs") {
            const trimmedCode = code.trim();
            const trimmedInstructions = modificationInstructions.trim();

            if (!trimmedCode && !trimmedInstructions) {
                setError("Provide code or describe what documentation you need.");
                return;
            }

            if (trimmedCode.length + trimmedInstructions.length > MAX_USER_INPUT_CHARS) {
                setError(`Your code and instructions exceed the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten them and try again.`);
                return;
            }

            userMessage = `Generate ${language} documentation.\n\nSource code or project details:\n${trimmedCode || "(Not provided)"}\n\nDocumentation request:\n${trimmedInstructions || "Generate appropriate technical documentation."}`;
            prompt = `You are a technical writer and software engineer. Generate accurate documentation using only the supplied source code and project details.

LANGUAGE / TECHNOLOGY: ${language}

SOURCE CODE OR PROJECT DETAILS:
${trimmedCode || "(Not provided)"}

DOCUMENTATION REQUEST:
${trimmedInstructions || "Generate appropriate technical documentation."}

Choose the relevant format: README, API documentation, class/method documentation, code comments, setup guide, or architecture explanation. Use clear Markdown headings and examples where supported by the input. For APIs, document methods, paths, parameters, request/response examples, status codes, and errors only when supported by the supplied material. Do not invent endpoints, dependencies, behavior, or test results; label missing information as needing confirmation.`;
        } else if ((mode === "modify" || mode === "patch")) {
            const trimmedCode = code.trim();
            const trimmedInstructions = modificationInstructions.trim();

            if (!trimmedCode || !trimmedInstructions) {
                setError("Please provide the code and describe the changes you want.");
                return;
            }

            if (
                trimmedCode.length + trimmedInstructions.length >
                MAX_USER_INPUT_CHARS
            ) {
                setError(
                    `Your code and instructions exceed the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten them and try again.`
                );
                return;
            }

            userMessage = `Modify this ${language} code.\n\nCode:\n${trimmedCode}\n\nRequested changes:\n${trimmedInstructions}`;

            prompt = `You are an expert software engineer. Modify the supplied ${language} code according to the user's instructions.

EXISTING CODE:
${trimmedCode}

REQUESTED CHANGES:
${trimmedInstructions}

Provide your answer using this structure:
1. Summary of Changes
2. Complete Modified Code
   - Return the complete updated code in a fenced code block labelled ${language}.
   - Do not omit required imports or surrounding code.
3. Explanation
4. Risks or Compatibility Notes
5. Suggested Tests

Preserve existing behavior unless the requested changes require altering it. Do not claim to have run tests. If an instruction is ambiguous, state your assumption.`;
        } else {
            const trimmedMessage = message.trim();

            if (!trimmedMessage) {
                return;
            }

            if (trimmedMessage.length > MAX_USER_INPUT_CHARS) {
                setError(
                    `Your prompt exceeds the ${MAX_USER_INPUT_CHARS.toLocaleString()}-character limit. Shorten it and try again.`
                );
                return;
            }

            userMessage = trimmedMessage;

            prompt =
                mode === "code"
                    ? `Generate production-quality code for the following requirement.

Requirement:
${trimmedMessage}

Please:
1. Provide the complete code.
2. Clearly identify the programming language.
3. Include necessary imports.
4. Briefly explain how the code works.
5. Mention any important setup or dependencies.`
                    : trimmedMessage;
        }

        requestInProgress.current = true;
        setLoading(true);
        setError("");

        // Keep only a few recent messages and cap their size to reduce prompt tokens.
        // This preserves useful follow-up context without resending huge code responses.
        const MAX_CONTEXT_MESSAGES = 6;
        const MAX_CONTEXT_CHARS_PER_MESSAGE = 1200;
        const previousConversation =
            mode === "chat" || mode === "code"
                ? messages
                    .slice(-MAX_CONTEXT_MESSAGES)
                    .map((chatMessage) => {
                        const role = chatMessage.role === "user" ? "User" : "AI";
                        const content = String(chatMessage.content || "").trim();
                        const compactContent =
                            content.length > MAX_CONTEXT_CHARS_PER_MESSAGE
                                ? `${content.slice(0, MAX_CONTEXT_CHARS_PER_MESSAGE)}\n[Earlier response shortened to save context.]`
                                : content;
                        return `${role}: ${compactContent}`;
                    })
                    .join("\n")
                : "";

        const CONTEXT_PREFIX = "You are continuing an ongoing conversation.\\n\\nPrevious conversation:\\n";
        const CONTEXT_MIDDLE = "\\n\\nCurrent user request:\\n";
        const CONTEXT_SUFFIX =
            "\\n\\nUse the previous conversation as context when it is relevant. Answer the current request directly. Do not unnecessarily repeat previous answers.";

        // Trim older context from the beginning, preferring a message/line boundary.
        // The current request is always preserved in full.
        const trimContextToBudget = (context, budget) => {
            if (budget <= 0 || !context) {
                return "";
            }

            if (context.length <= budget) {
                return context;
            }

            const tail = context.slice(-budget);
            const newlineBoundary = tail.indexOf("\\n");
            if (newlineBoundary >= 0 && newlineBoundary < Math.min(400, budget)) {
                return tail.slice(newlineBoundary + 1).trimStart();
            }

            const wordBoundary = tail.indexOf(" ");
            if (wordBoundary >= 0 && wordBoundary < Math.min(120, budget)) {
                return tail.slice(wordBoundary + 1).trimStart();
            }

            return tail;
        };

        let contextualPrompt = prompt;

        if (previousConversation) {
            const fixedLength =
                CONTEXT_PREFIX.length +
                CONTEXT_MIDDLE.length +
                prompt.length +
                CONTEXT_SUFFIX.length;
            const availableContextChars = Math.max(
                0,
                MAX_REQUEST_PROMPT_CHARS - fixedLength
            );
            const boundedContext = trimContextToBudget(
                previousConversation,
                availableContextChars
            );

            contextualPrompt = boundedContext
                ? `${CONTEXT_PREFIX}${boundedContext}${CONTEXT_MIDDLE}${prompt}${CONTEXT_SUFFIX}`
                : prompt;
        }

        // Safety guard: the assembled request must never exceed the configured cap.
        if (contextualPrompt.length > MAX_REQUEST_PROMPT_CHARS) {
            setError(
                "This request is too large to send safely. Shorten your prompt or code and try again."
            );
            requestInProgress.current = false;
            setLoading(false);
            return;
        }

        setMessages((previousMessages) => [
            ...previousMessages,
            {
                role: "user",
                content: userMessage,
                mode,
            },
        ]);

        if (mode === "chat" || mode === "code") {
            setMessage("");
        }

        if (
            mode === "debug" ||
            mode === "explain" ||
            mode === "review" ||
            (mode === "modify" || mode === "patch")
        ) {
            setCode("");
            setErrorDetails("");
        }

        // Keep the exact assembled request so a failed call can be retried unchanged.
        lastFailedRequest.current = {
            contextualPrompt,
            mode,
            projectId: selectedProjectId ? Number(selectedProjectId) : null,
        };

        const requestStartedAt = performance.now();

        const controller = new AbortController();
        activeRequestController.current = controller;

        try {
            const data = await apiRequest("/api/ai/chat", {
                method: "POST",
                signal: controller.signal,
                body: JSON.stringify({
                    message: contextualPrompt,
                    projectId: selectedProjectId ? Number(selectedProjectId) : null,
                }),
            });
            if (
                activeRequestController.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }
            const responseTimeMs = Math.max(
                0,
                Math.round(performance.now() - requestStartedAt)
            );

            setMessages((previousMessages) => [
                ...previousMessages,
                {
                    role: "assistant",
                    content: data.response,
                    mode,
                    responseTimeMs,
                },
            ]);
            lastFailedRequest.current = null;
        } catch (error) {

            if (activeRequestController.current !== controller) {
                return;
            }

            const rawError = String(error?.message || "");
            const normalizedError = rawError.toLowerCase();

            if (error?.name === "AbortError") {
                setError("Request cancelled. You can retry the same request when you're ready.");
            } else if (
                normalizedError.includes("429") ||
                normalizedError.includes("resource_exhausted") ||
                normalizedError.includes("quota") ||
                normalizedError.includes("rate limit")
            ) {
                setError(
                    "Gemini API quota is currently exhausted. Please wait until your quota resets or check your Gemini API usage and billing limits."
                );
            } else if (
                normalizedError.includes("timeout") ||
                normalizedError.includes("timed out") ||
                normalizedError.includes("abort")
            ) {
                setError(
                    "The AI request took too long and may have timed out. Please try again with a shorter prompt. If this keeps happening, check the backend and Gemini service status."
                );
            } else if (
                normalizedError.includes("failed to fetch") ||
                normalizedError.includes("networkerror") ||
                normalizedError.includes("network error") ||
                normalizedError.includes("connection refused")
            ) {
                setError(
                    "Could not connect to the DevAI Hub backend. Check that the Spring Boot server is running and try again."
                );
            } else {
                setError(rawError || "Failed to get AI response. Please try again.");
            }
        } finally {
            if (activeRequestController.current === controller) {
                activeRequestController.current = null;
                requestInProgress.current = false;
                setLoading(false);
            }
        }
    };


    const handleRetry = async () => {
        const failedRequest = lastFailedRequest.current;

        if (!failedRequest || requestInProgress.current || loading) {
            return;
        }

        if (projectContextUnavailable) {
            setError(
                "Select an accessible project or clear the invalid project context."
            );
            return;
        }

        const currentProjectId = selectedProjectId
            ? Number(selectedProjectId)
            : null;

        const failedProjectId =
            failedRequest.projectId ?? null;

        if (
            failedProjectId !== currentProjectId ||
            failedRequest.mode !== mode
        ) {
            lastFailedRequest.current = null;

            setError(
                "The AI mode or project context has changed. Submit a new request."
            );

            return;
        }

        requestInProgress.current = true;

        setLoading(true);
        setError("");

        const requestStartedAt = performance.now();
        const controller = new AbortController();
        activeRequestController.current = controller;

        try {
            const data = await apiRequest("/api/ai/chat", {
                method: "POST",
                signal: controller.signal,
                body: JSON.stringify({
                    message: failedRequest.contextualPrompt,
                    projectId: failedRequest.projectId ?? null,
                }),
            });
            if (
                activeRequestController.current !== controller ||
                controller.signal.aborted
            ) {
                return;
            }
            const responseTimeMs = Math.max(
                0,
                Math.round(performance.now() - requestStartedAt)
            );

            setMessages((previousMessages) => [
                ...previousMessages,
                {
                    role: "assistant",
                    content: data.response,
                    mode: failedRequest.mode,
                    responseTimeMs,
                },
            ]);

            lastFailedRequest.current = null;
        } catch (retryError) {
            if (activeRequestController.current !== controller) {
                return;
            }

            const rawError = String(retryError?.message || "");
            const normalizedError = rawError.toLowerCase();

            if (retryError?.name === "AbortError") {
                setError("Request cancelled. You can retry the same request when you're ready.");
            } else if (
                normalizedError.includes("429") ||
                normalizedError.includes("resource_exhausted") ||
                normalizedError.includes("quota") ||
                normalizedError.includes("rate limit")
            ) {
                setError(
                    "Gemini API quota is currently exhausted. Please wait until your quota resets or check your Gemini API usage and billing limits."
                );
            } else if (
                normalizedError.includes("timeout") ||
                normalizedError.includes("timed out") ||
                normalizedError.includes("abort")
            ) {
                setError(
                    "The AI request took too long and may have timed out. Please try again with a shorter prompt. If this keeps happening, check the backend and Gemini service status."
                );
            } else if (
                normalizedError.includes("failed to fetch") ||
                normalizedError.includes("networkerror") ||
                normalizedError.includes("network error") ||
                normalizedError.includes("connection refused")
            ) {
                setError(
                    "Could not connect to the DevAI Hub backend. Check that the Spring Boot server is running and try again."
                );
            } else {
                setError(rawError || "Retry failed. Please try again.");
            }
        } finally {
            if (activeRequestController.current === controller) {
                activeRequestController.current = null;
                requestInProgress.current = false;
                setLoading(false);
            }
        }
    };

    const handleClearChat = () => {
        setReviewResult(null);
        lastFailedRequest.current = null;
        setMessages([]);
        setError("");
        setCopiedMessage(null);
    };

    const renderInlineCode = (text) => {
        const parts = text.split(
            /(`[^`]+`|\*\*[^*]+\*\*|__[^_]+__|\*[^*]+\*|_[^_]+_)/g
        );

        return parts.map((part, index) => {
            if (part.startsWith("`") && part.endsWith("`")) {
                return (
                    <code
                        key={index}
                        style={{
                            padding: "2px 5px",
                            borderRadius: "4px",
                            backgroundColor: "#f0f0f0",
                            fontFamily: "Consolas, Monaco, 'Courier New', monospace",
                            fontSize: "0.92em",
                        }}
                    >
                        {part.slice(1, -1)}
                    </code>
                );
            }

            if (
                (part.startsWith("**") && part.endsWith("**")) ||
                (part.startsWith("__") && part.endsWith("__"))
            ) {
                return <strong key={index}>{part.slice(2, -2)}</strong>;
            }

            if (
                (part.startsWith("*") && part.endsWith("*")) ||
                (part.startsWith("_") && part.endsWith("_"))
            ) {
                return <em key={index}>{part.slice(1, -1)}</em>;
            }

            return <span key={index}>{part}</span>;
        });
    };

    const renderAIResponse = (content) => {
        const parts = String(content || "").split(/(```[\s\S]*?```)/g);

        const knownLanguages = [
            "java", "javascript", "js", "jsx", "react",
            "python", "sql", "typescript", "ts", "tsx",
            "html", "css", "json", "xml", "bash", "shell",
            "text", "txt", "markdown", "md", "diff",
            "yaml", "yml", "properties", "gradle", "xml",
            "c", "cpp", "csharp", "go", "rust", "php",
        ];

        const containerStyle = {
            textAlign: "left",
            width: "100%",
            minWidth: 0,
            boxSizing: "border-box",
            overflowWrap: "anywhere",
        };

        const parseTableCells = (line) =>
            line.trim().replace(/^\|/, "").replace(/\|$/, "")
                .split(/(?<!\\)\|/)
                .map((cell) => cell.replace(/\\\|/g, "|").trim());

        const isTableSeparator = (line) =>
            /^\|?\s*:?-{3,}:?\s*(\|\s*:?-{3,}:?\s*)+\|?$/.test(line.trim());

        return (
            <div style={containerStyle}>
                {parts.map((part, partIndex) => {
                    // Fenced code blocks
                    if (part.startsWith("```") && part.endsWith("```")) {
                        const lines = part
                            .slice(3, -3)
                            .replace(/^\r?\n/, "")
                            .replace(/\r?\n$/, "")
                            .split("\n");

                        const firstLine = lines[0]?.trim() || "";
                        const hasLanguage = knownLanguages.includes(
                            firstLine.toLowerCase()
                        );

                        const language = hasLanguage ? firstLine : "";
                        const codeContent = (
                            hasLanguage ? lines.slice(1) : lines
                        ).join("\n");

                        return (
                            <div
                                key={partIndex}
                                style={{
                                    width: "100%",
                                    maxWidth: "100%",
                                    minWidth: 0,
                                    margin: "14px 0",
                                    overflow: "hidden",
                                    textAlign: "left",
                                }}
                            >
                                {language && (
                                    <div
                                        style={{
                                            padding: "7px 12px",
                                            backgroundColor: "#e9e9e9",
                                            border: "1px solid #ddd",
                                            borderBottom: "none",
                                            borderRadius: "8px 8px 0 0",
                                            fontSize: "12px",
                                            fontWeight: "bold",
                                            textAlign: "left",
                                            textTransform: "uppercase",
                                        }}
                                    >
                                        {language}
                                    </div>
                                )}

                                <pre
                                    style={{
                                        display: "block",
                                        width: "100%",
                                        maxWidth: "100%",
                                        boxSizing: "border-box",
                                        margin: 0,
                                        padding: "14px",
                                        backgroundColor: "#f4f4f4",
                                        border: "1px solid #ddd",
                                        borderRadius: language
                                            ? "0 0 8px 8px"
                                            : "8px",
                                        overflowX: "auto",
                                        overflowY: "hidden",
                                        fontFamily:
                                            "Consolas, Monaco, 'Courier New', monospace",
                                        fontSize: "14px",
                                        lineHeight: "1.55",
                                        whiteSpace: "pre",
                                        textAlign: "left",
                                        tabSize: 4,
                                    }}
                                >
                                <code
                                    style={{
                                        display: "block",
                                        fontFamily: "inherit",
                                        textAlign: "left",
                                    }}
                                >
                                    {codeContent}
                                </code>
                            </pre>
                            </div>
                        );
                    }

                    const lines = part.split("\n");
                    const elements = [];
                    let lineIndex = 0;

                    while (lineIndex < lines.length) {
                        const line = lines[lineIndex];
                        const trimmedLine = line.trim();

                        // Empty line
                        if (!trimmedLine) {
                            elements.push(
                                <div
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{ height: "8px" }}
                                />
                            );
                            lineIndex++;
                            continue;
                        }

                        // Markdown table
                        if (
                            lineIndex + 1 < lines.length &&
                            trimmedLine.includes("|") &&
                            isTableSeparator(lines[lineIndex + 1])
                        ) {
                            const headers = parseTableCells(line);
                            const rows = [];
                            lineIndex += 2;

                            while (
                                lineIndex < lines.length &&
                                lines[lineIndex].trim().includes("|")
                                ) {
                                rows.push(parseTableCells(lines[lineIndex]));
                                lineIndex++;
                            }

                            elements.push(
                                <div
                                    key={`${partIndex}-table-${lineIndex}`}
                                    style={{
                                        width: "100%",
                                        maxWidth: "100%",
                                        overflowX: "auto",
                                        margin: "12px 0",
                                        textAlign: "left",
                                    }}
                                >
                                    <table
                                        style={{
                                            width: "100%",
                                            borderCollapse: "collapse",
                                            textAlign: "left",
                                            fontSize: "14px",
                                        }}
                                    >
                                        <thead>
                                        <tr>
                                            {headers.map((header, index) => (
                                                <th
                                                    key={index}
                                                    style={{
                                                        border: "1px solid #ddd",
                                                        padding: "9px",
                                                        backgroundColor: "#f0f0f0",
                                                        textAlign: "left",
                                                    }}
                                                >
                                                    {renderInlineCode(header)}
                                                </th>
                                            ))}
                                        </tr>
                                        </thead>

                                        <tbody>
                                        {rows.map((row, rowIndex) => (
                                            <tr key={rowIndex}>
                                                {headers.map((_, cellIndex) => (
                                                    <td
                                                        key={cellIndex}
                                                        style={{
                                                            border: "1px solid #ddd",
                                                            padding: "9px",
                                                            verticalAlign: "top",
                                                            textAlign: "left",
                                                        }}
                                                    >
                                                        {renderInlineCode(
                                                            row[cellIndex] || ""
                                                        )}
                                                    </td>
                                                ))}
                                            </tr>
                                        ))}
                                        </tbody>
                                    </table>
                                </div>
                            );

                            continue;
                        }

                        // Markdown headings
                        const headingMatch = trimmedLine.match(
                            /^(#{1,6})\s+(.+)$/
                        );

                        if (headingMatch) {
                            const HeadingTag =
                                headingMatch[1].length === 1
                                    ? "h2"
                                    : headingMatch[1].length <= 3
                                        ? "h3"
                                        : "h4";

                            elements.push(
                                <HeadingTag
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{
                                        marginTop: "16px",
                                        marginBottom: "8px",
                                        textAlign: "left",
                                    }}
                                >
                                    {renderInlineCode(headingMatch[2])}
                                </HeadingTag>
                            );

                            lineIndex++;
                            continue;
                        }

                        // Horizontal rule
                        if (/^([-*_])\1{2,}$/.test(trimmedLine)) {
                            elements.push(
                                <hr
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{
                                        border: 0,
                                        borderTop: "1px solid #ddd",
                                        margin: "16px 0",
                                    }}
                                />
                            );

                            lineIndex++;
                            continue;
                        }

                        // Blockquote
                        if (trimmedLine.startsWith(">")) {
                            elements.push(
                                <blockquote
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{
                                        margin: "10px 0",
                                        padding: "8px 14px",
                                        borderLeft: "3px solid #999",
                                        backgroundColor: "#f8f8f8",
                                        textAlign: "left",
                                    }}
                                >
                                    {renderInlineCode(
                                        trimmedLine.replace(/^>\s?/, "")
                                    )}
                                </blockquote>
                            );

                            lineIndex++;
                            continue;
                        }

                        // Unordered list
                        const bulletMatch = trimmedLine.match(/^[-*+]\s+(.+)$/);

                        if (bulletMatch) {
                            elements.push(
                                <div
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{
                                        marginLeft: "18px",
                                        marginBottom: "5px",
                                        textAlign: "left",
                                    }}
                                >
                                    • {renderInlineCode(bulletMatch[1])}
                                </div>
                            );

                            lineIndex++;
                            continue;
                        }

                        // Ordered list
                        const numberedMatch = trimmedLine.match(
                            /^(\d+)[.)]\s+(.+)$/
                        );

                        if (numberedMatch) {
                            elements.push(
                                <div
                                    key={`${partIndex}-${lineIndex}`}
                                    style={{
                                        marginLeft: "18px",
                                        marginBottom: "5px",
                                        textAlign: "left",
                                    }}
                                >
                                    {numberedMatch[1]}.{" "}
                                    {renderInlineCode(numberedMatch[2])}
                                </div>
                            );

                            lineIndex++;
                            continue;
                        }

                        // Normal paragraph
                        elements.push(
                            <div
                                key={`${partIndex}-${lineIndex}`}
                                style={{
                                    marginBottom: "7px",
                                    textAlign: "left",
                                    whiteSpace: "pre-wrap",
                                    overflowWrap: "anywhere",
                                }}
                            >
                                {renderInlineCode(line)}
                            </div>
                        );

                        lineIndex++;
                    }

                    return (
                        <div
                            key={partIndex}
                            style={containerStyle}
                        >
                            {elements}
                        </div>
                    );
                })}
            </div>
        );
    };

    const handleProjectChange = (event) => {
        const nextProjectId = event.target.value;
        if (nextProjectId === selectedProjectId) {
            return;
        }

        // Do not mix messages or retry requests from different project contexts.
        updateParams({
            projectId: nextProjectId || null
        });
        setReviewResult(null);
        setReviewFiles([]);
        setMessages([]);
        lastFailedRequest.current = null;
        setError("");
        setCopiedMessage(null);
    };

    const handleModeChange = (newMode) => {
        if (requestInProgress.current || loading) return;
        updateParams({
            mode: newMode
        });
        setError("");
    };
    const reviewFindings = Array.isArray(reviewResult?.findings)
        ? reviewResult.findings
        : [];
    const normalizeReviewValue = (value) =>
        String(value || "").trim().toUpperCase() || "UNKNOWN";

    const reviewSeverityOptions = [
        "ALL",
        "CRITICAL",
        "HIGH",
        "MEDIUM",
        "LOW",
        "INFORMATIONAL",
        ...new Set(
            reviewFindings
                .map((finding) =>
                    normalizeReviewValue(finding.severity)
                )
                .filter((severity) =>
                    ![
                        "ALL",
                        "CRITICAL",
                        "HIGH",
                        "MEDIUM",
                        "LOW",
                        "INFORMATIONAL",
                    ].includes(severity)
                )
        ),
    ];

    const reviewCategoryOptions = [
        "ALL",
        "SECURITY",
        "BUG",
        "PERFORMANCE",
        "QUALITY",
        ...new Set(
            reviewFindings
                .map((finding) =>
                    normalizeReviewValue(finding.category)
                )
                .filter((category) =>
                    ![
                        "ALL",
                        "SECURITY",
                        "BUG",
                        "PERFORMANCE",
                        "QUALITY",
                    ].includes(category)
                )
        ),
    ];

    const filteredReviewFindings = reviewFindings
        .map((finding, originalIndex) => ({
            finding,
            originalIndex,
        }))
        .filter(({ finding }) => {
            const severity = normalizeReviewValue(
                finding.severity
            );

            const category = normalizeReviewValue(
                finding.category
            );

            const matchesSeverity =
                reviewSeverityFilter === "ALL" ||
                severity === reviewSeverityFilter;

            const matchesCategory =
                reviewCategoryFilter === "ALL" ||
                category === reviewCategoryFilter;

            return matchesSeverity && matchesCategory;
        });
    const severityCounts = {
        CRITICAL: 0,
        HIGH: 0,
        MEDIUM: 0,
        LOW: 0,
        INFORMATIONAL: 0,
        UNKNOWN: 0,
    };

    reviewFindings.forEach((finding) => {
        const severity = String(finding?.severity || "")
            .trim()
            .toUpperCase();

        if (
            Object.prototype.hasOwnProperty.call(
                severityCounts,
                severity
            )
        ) {
            severityCounts[severity]++;
        } else {
            severityCounts.UNKNOWN++;
        }
    });
    const reviewSeverityStyles = {
        CRITICAL: {
            color: "#b91c1c",
            background: "#fee2e2",
        },
        HIGH: {
            color: "#c2410c",
            background: "#ffedd5",
        },
        MEDIUM: {
            color: "#a16207",
            background: "#fef9c3",
        },
        LOW: {
            color: "#1d4ed8",
            background: "#dbeafe",
        },
        INFORMATIONAL: {
            color: "#475569",
            background: "#f1f5f9",
        },
        UNKNOWN: {
            color: "#4b5563",
            background: "#f3f4f6",
        },
    };
    const severitySummary = [
        {
            label: "Total Findings",
            count: reviewFindings.length,
            color: "#374151",
        },
        {
            label: "Critical",
            count: severityCounts.CRITICAL,
            color: "#b91c1c",
        },
        {
            label: "High",
            count: severityCounts.HIGH,
            color: "#ea580c",
        },
        {
            label: "Medium",
            count: severityCounts.MEDIUM,
            color: "#ca8a04",
        },
        {
            label: "Low",
            count: severityCounts.LOW,
            color: "#2563eb",
        },
        {
            label: "Informational",
            count: severityCounts.INFORMATIONAL,
            color: "#64748b",
        },
        ...(severityCounts.UNKNOWN > 0
            ? [{
                label: "Unknown",
                count: severityCounts.UNKNOWN,
                color: "#6b7280",
            }]
            : []),
    ];
    const handleCopySuggestedCode = async (
        suggestedCode,
        findingIndex
    ) => {
        if (
            typeof suggestedCode !== "string" ||
            !suggestedCode.trim()
        ) {
            return;
        }

        setReviewCopyError("");
        setCopiedReviewFinding(null);

        try {
            await navigator.clipboard.writeText(
                suggestedCode
            );

            setCopiedReviewFinding(findingIndex);
        } catch (error) {
            console.error(
                "Failed to copy suggested code:",
                error
            );

            setReviewCopyError(
                "Unable to copy code. Please copy it manually."
            );
        }
    };
    const isSubmitDisabled =
        loading ||
        (mode === "review"
            ? (reviewInputType === "code" ? !code.trim() || code.length > 100000 : !reviewFiles.length)
            : mode === "debug"
                ? !code.trim() || !errorDetails.trim()
                : (mode === "modify" || mode === "patch")
                    ? !code.trim() || !modificationInstructions.trim()
                    : mode === "docs"
                        ? !code.trim() && !modificationInstructions.trim()
                        : mode === "explain" || mode === "review"
                            ? !code.trim()
                            : !message.trim());

    return (
        <div
            style={{
                maxWidth: "900px",
                margin: "0 auto",
                padding: "24px",
            }}
        >
            <div
                style={{
                    display: "flex",
                    justifyContent: "space-between",
                    alignItems: "center",
                    marginBottom: "20px",
                    gap: "20px",
                }}
            >
                <div>
                    <h1>AI Developer Assistant</h1>

                    <p>
                        Ask questions, generate code, debug problems,
                        explain code, review code, and get development
                        assistance.
                    </p>
                </div>

                {messages.length > 0 && (
                    <button
                        type="button"
                        onClick={handleClearChat}
                        disabled={loading}
                        style={{
                            padding: "8px 14px",
                            cursor: loading ? "not-allowed" : "pointer",
                            whiteSpace: "nowrap",
                        }}
                    >
                        Clear Chat
                    </button>
                )}
            </div>

            {/* Optional project context */}
            <section
                aria-labelledby="ai-project-context-heading"
                style={{
                    marginBottom: "20px",
                    padding: "16px",
                    border: "1px solid #ddd",
                    borderRadius: "10px",
                    backgroundColor: "#fafafa",
                }}
            >
                <label
                    id="ai-project-context-heading"
                    htmlFor="ai-project-select"
                    style={{
                        display: "block",
                        marginBottom: "8px",
                        fontWeight: "bold",
                    }}
                >
                    Project context (optional)
                </label>
                <select
                    id="ai-project-select"
                    value={selectedProjectId}
                    onChange={handleProjectChange}
                    disabled={loading || projectsLoading}
                    style={{
                        width: "100%",
                        maxWidth: "520px",
                        padding: "10px",
                        border: "1px solid #bbb",
                        borderRadius: "6px",
                        backgroundColor: "#fff",
                    }}
                >
                    <option value="">Standalone AI — no project selected</option>
                    {projects.map((project) => (
                        <option key={project.id} value={String(project.id)}>
                            {project.name || `Project #${project.id}`}
                        </option>
                    ))}
                </select>

                {params.has("projectId") && (
                    <div style={{ marginTop: "8px" }}>

                        {invalidProjectId ? (
                            <p style={{ color: "#b91c1c" }}>
                                Invalid project ID.
                            </p>
                        ) : projectsLoading ? (
                            <p>Restoring project context...</p>
                        ) : projectsError ? (
                            <p style={{ color: "#b91c1c" }}>
                                Project context could not be verified.
                            </p>
                        ) : !selectedProjectId ? (
                            <p style={{ color: "#b91c1c" }}>
                                The requested project is unavailable
                                or you do not have access to it.
                            </p>
                        ) : null}

                        {projectContextUnavailable && (
                            <button
                                type="button"
                                disabled={loading}
                                onClick={() =>
                                    updateParams({
                                        projectId: null
                                    })
                                }
                            >
                                Clear Project Context
                            </button>
                        )}

                    </div>
                )}

                <p style={{ margin: "8px 0 0", fontSize: "13px", color: "#555" }}>
                    {projectsLoading
                        ? "Loading your accessible projects..."
                        : selectedProjectId
                            ? "The assistant will use this project's authorized context when answering."
                            : "Choose a project to let the assistant use its project context, or keep standalone mode."}
                </p>
                {projectsError && (
                    <p role="alert" style={{ margin: "8px 0 0", color: "#b42318" }}>
                        {projectsError} You can still use standalone AI assistance.
                    </p>
                )}
            </section>

            {/* Assistant Modes */}
            <div
                style={{
                    display: "flex",
                    gap: "10px",
                    marginBottom: "20px",
                    flexWrap: "wrap",
                }}
            >
                <button
                    type="button"
                    onClick={() => handleModeChange("chat")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "chat" ? "bold" : "normal",
                    }}
                >
                    💬 Chat
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("code")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "code" ? "bold" : "normal",
                    }}
                >
                    💻 Generate Code
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("modify")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "modify" ? "bold" : "normal",
                    }}
                >
                    🛠️ Modify Code
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("patch")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "patch" ? "bold" : "normal",
                    }}
                >
                    🩹 Generate Patch
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("docs")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "docs" ? "bold" : "normal",
                    }}
                >
                    📝 Generate Documentation
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("debug")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "debug" ? "bold" : "normal",
                    }}
                >
                    🐛 Debug Code
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("explain")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "explain" ? "bold" : "normal",
                    }}
                >
                    🔍 Explain Code
                </button>

                <button
                    type="button"
                    onClick={() => handleModeChange("review")}
                    style={{
                        padding: "10px 18px",
                        cursor: "pointer",
                        fontWeight: mode === "review" ? "bold" : "normal",
                    }}
                >
                    📝 Code Review
                </button>
            </div>

            {/* Current Mode */}
            <div
                style={{
                    marginBottom: "16px",
                    padding: "12px",
                    border: "1px solid #ddd",
                    borderRadius: "8px",
                    backgroundColor: "#f8f8f8",
                }}
            >
                <strong>
                    {mode === "chat"
                        ? "Chat Mode"
                        : mode === "code"
                            ? "Code Generation Mode"
                            : mode === "patch"
                                ? "Code Patch Generation Mode"
                                : mode === "modify"
                                    ? "Code Modification Mode"
                                    : mode === "docs"
                                        ? "Documentation Generation Mode"
                                        : mode === "debug"
                                            ? "Debug Code Mode"
                                            : mode === "explain"
                                                ? "Explain Code Mode"
                                                : "Code Review Mode"}
                </strong>

                <div style={{ marginTop: "6px" }}>
                    {mode === "chat"
                        ? "Ask the AI assistant a general development question."
                        : mode === "code"
                            ? "Describe what you want to build and the AI will generate code."
                            : mode === "patch"
                                ? "Paste existing code and describe the changes. The AI will generate a unified diff patch and explain its changes."
                                : mode === "modify"
                                    ? "Paste existing code and describe the exact changes you want. The AI will return a complete revised version and explain the changes."
                                    : mode === "docs"
                                        ? "Optionally paste source code or project details, then specify the documentation you need, such as JavaDoc, a README, API documentation, or setup instructions."
                                        : mode === "debug"
                                            ? "Provide your code and error details so the AI can diagnose and fix the problem."
                                            : mode === "explain"
                                                ? "Paste your code and get a structured explanation at your chosen level."
                                                : "Paste your code and receive a professional review covering quality, security, performance, and maintainability."}
                </div>
            </div>

            {/* Chat History */}
            {messages.length > 0 && (
                <div
                    style={{
                        marginBottom: "24px",
                        display: "flex",
                        flexDirection: "column",
                        gap: "14px",
                    }}
                >
                    {messages.map((chatMessage, index) => (
                        <div
                            key={index}
                            style={{
                                padding: "16px",
                                border: "1px solid #ddd",
                                borderRadius: "10px",
                                backgroundColor:
                                    chatMessage.role === "user"
                                        ? "#f5f5f5"
                                        : "#ffffff",
                            }}
                        >
                            <div>
                                <strong>
                                    {chatMessage.role === "user"
                                        ? "You"
                                        : "AI Assistant"}
                                </strong>

                                {chatMessage.mode === "code" && (
                                    <span
                                        style={{
                                            marginLeft: "10px",
                                            fontSize: "12px",
                                            padding: "3px 7px",
                                            border: "1px solid #ccc",
                                            borderRadius: "5px",
                                        }}
                                    >
                                        Code
                                    </span>
                                )}

                                {(chatMessage.mode === "modify" || chatMessage.mode === "patch") && (
                                    <span style={{ marginLeft: "10px", fontSize: "12px", padding: "3px 7px", border: "1px solid #ccc", borderRadius: "5px" }}>
                                        Modified Code
                                    </span>
                                )}

                                {chatMessage.mode === "debug" && (
                                    <span
                                        style={{
                                            marginLeft: "10px",
                                            fontSize: "12px",
                                            padding: "3px 7px",
                                            border: "1px solid #ccc",
                                            borderRadius: "5px",
                                        }}
                                    >
                                        Debug
                                    </span>
                                )}

                                {chatMessage.mode === "explain" && (
                                    <span
                                        style={{
                                            marginLeft: "10px",
                                            fontSize: "12px",
                                            padding: "3px 7px",
                                            border: "1px solid #ccc",
                                            borderRadius: "5px",
                                        }}
                                    >
                                        Explanation
                                    </span>
                                )}

                                {chatMessage.mode === "review" && (
                                    <span
                                        style={{
                                            marginLeft: "10px",
                                            fontSize: "12px",
                                            padding: "3px 7px",
                                            border: "1px solid #ccc",
                                            borderRadius: "5px",
                                        }}
                                    >
                                        Review
                                    </span>
                                )}
                                {chatMessage.mode === "docs" && (
                                    <span
                                        style={{
                                            marginLeft: "10px",
                                            fontSize: "12px",
                                            padding: "3px 7px",
                                            border: "1px solid #ccc",
                                            borderRadius: "5px",
                                        }}
                                    >
        Documentation
    </span>
                                )}
                            </div>

                            <div
                                style={{
                                    marginTop: "8px",
                                    lineHeight: "1.6",
                                    overflowX: "auto",
                                    overflowWrap: "anywhere",
                                }}
                            >
                                {chatMessage.role === "assistant" ? (
                                    renderAIResponse(chatMessage.content)
                                ) : (
                                    <div style={{ whiteSpace: "pre-wrap" }}>
                                        {chatMessage.content}
                                    </div>
                                )}
                            </div>

                            {chatMessage.role === "assistant" && Number.isFinite(chatMessage.responseTimeMs) && (
                                <div
                                    style={{
                                        marginTop: "10px",
                                        color: "#666",
                                        fontSize: "12px",
                                    }}
                                    aria-label={`AI response time ${(
                                        chatMessage.responseTimeMs / 1000
                                    ).toFixed(2)} seconds`}
                                >
                                    Response time: {(chatMessage.responseTimeMs / 1000).toFixed(2)}s
                                </div>
                            )}

                            {chatMessage.role === "assistant" && (
                                <button
                                    type="button"
                                    onClick={() =>
                                        handleCopy(
                                            chatMessage.content,
                                            index
                                        )
                                    }
                                    style={{
                                        marginTop: "10px",
                                        padding: "6px 12px",
                                        border: "1px solid #ccc",
                                        borderRadius: "6px",
                                        backgroundColor: "#f8f8f8",
                                        color: "#333",
                                        cursor: "pointer",
                                        fontSize: "13px",
                                    }}
                                >
                                    {copiedMessage === index
                                        ? "✅ Copied!"
                                        : "📋 Copy"}
                                </button>
                            )}
                        </div>
                    ))}
                </div>
            )}
            {/* Structured Code Review Results */}
            {mode === "review" && reviewResult && (
                <section
                    style={{
                        marginBottom: "24px",
                        padding: "20px",
                        border: "1px solid #ddd",
                        borderRadius: "10px",
                        textAlign: "left",
                        overflowWrap: "anywhere",
                    }}
                >
                    <h2 style={{ marginTop: 0 }}>
                        Code Review Results
                    </h2>
                    {/* Severity Summary */}
                    {Array.isArray(reviewResult.findings) && (
                        <div
                            style={{
                                display: "grid",
                                gridTemplateColumns:
                                    "repeat(auto-fit, minmax(120px, 1fr))",
                                gap: "12px",
                                marginTop: "16px",
                                marginBottom: "24px",
                            }}
                        >
                            {severitySummary.map((item) => (
                                <div
                                    key={item.label}
                                    style={{
                                        padding: "16px",
                                        border: "1px solid #ddd",
                                        borderTop: `4px solid ${item.color}`,
                                        borderRadius: "8px",
                                        textAlign: "center",
                                        backgroundColor: "#f9fafb",
                                    }}
                                >
                                    <div
                                        style={{
                                            fontSize: "28px",
                                            fontWeight: "bold",
                                            color: item.color,
                                        }}
                                    >
                                        {item.count}
                                    </div>

                                    <div
                                        style={{
                                            marginTop: "6px",
                                            fontSize: "13px",
                                            fontWeight: "500",
                                            color: "#4b5563",
                                        }}
                                    >
                                        {item.label}
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                    {reviewCopyError && (
                        <p
                            role="alert"
                            style={{
                                color: "#b91c1c",
                                fontSize: "14px",
                            }}
                        >
                            {reviewCopyError}
                        </p>
                    )}
                    <h3>Overall Assessment</h3>

                    <div style={{ whiteSpace: "pre-wrap" }}>
                        {reviewResult.overallAssessment ||
                            "No assessment available."}
                    </div>
                    {/* Review Findings Filters */}
                    {reviewFindings.length > 0 && (
                        <div
                            style={{
                                padding: "16px",
                                marginTop: "20px",
                                marginBottom: "20px",
                                border: "1px solid #ddd",
                                borderRadius: "8px",
                            }}
                        >
                            <h3 style={{ marginTop: 0 }}>
                                Filter Findings
                            </h3>

                            <div
                                style={{
                                    display: "flex",
                                    flexWrap: "wrap",
                                    gap: "16px",
                                    alignItems: "flex-end",
                                }}
                            >
                                {/* Severity Filter */}
                                <div style={{ flex: "1 1 180px" }}>
                                    <label
                                        style={{
                                            display: "block",
                                            marginBottom: "8px",
                                            fontWeight: "bold",
                                        }}
                                    >
                                        Severity
                                    </label>

                                    <select
                                        aria-label="Filter by severity"
                                        value={reviewSeverityFilter}
                                        onChange={(e) =>
                                            setReviewSeverityFilter(
                                                e.target.value
                                            )
                                        }
                                        style={{
                                            width: "100%",
                                            padding: "10px",
                                            borderRadius: "6px",
                                        }}
                                    >
                                        {reviewSeverityOptions.map((severity) => (
                                            <option
                                                key={severity}
                                                value={severity}
                                            >
                                                {severity === "ALL"
                                                    ? "All Severities"
                                                    : severity}
                                            </option>
                                        ))}
                                    </select>
                                </div>

                                {/* Category Filter */}
                                <div style={{ flex: "1 1 180px" }}>
                                    <label
                                        style={{
                                            display: "block",
                                            marginBottom: "8px",
                                            fontWeight: "bold",
                                        }}
                                    >
                                        Category
                                    </label>

                                    <select
                                        aria-label="Filter by category"
                                        value={reviewCategoryFilter}
                                        onChange={(e) =>
                                            setReviewCategoryFilter(
                                                e.target.value
                                            )
                                        }
                                        style={{
                                            width: "100%",
                                            padding: "10px",
                                            borderRadius: "6px",
                                        }}
                                    >
                                        {reviewCategoryOptions.map((category) => (
                                            <option
                                                key={category}
                                                value={category}
                                            >
                                                {category === "ALL"
                                                    ? "All Categories"
                                                    : category}
                                            </option>
                                        ))}
                                    </select>
                                </div>

                                {/* Reset Filters */}
                                <button
                                    type="button"
                                    onClick={() => {
                                        setReviewSeverityFilter("ALL");
                                        setReviewCategoryFilter("ALL");
                                    }}
                                    style={{
                                        padding: "10px 16px",
                                        borderRadius: "6px",
                                        cursor: "pointer",
                                    }}
                                >
                                    Reset Filters
                                </button>
                            </div>

                            <p
                                style={{
                                    marginTop: "16px",
                                    marginBottom: 0,
                                    fontSize: "14px",
                                }}
                            >
                                Showing {filteredReviewFindings.length} of{" "}
                                {reviewFindings.length} findings
                            </p>
                        </div>
                    )}
                    <h3>
                        Total Findings:{" "}
                        {Array.isArray(reviewResult.findings)
                            ? reviewResult.findings.length
                            : "Unavailable"}
                    </h3>

                    {!Array.isArray(reviewResult.findings) ? (
                        <p>Review findings are unavailable.</p>
                    ) : reviewResult.findings.length === 0 ? (
                        <p style={{ color: "#15803d" }}>
                            No issues were reported by the AI reviewer.
                        </p>
                    ) : filteredReviewFindings.length === 0 ? (
                        <div
                            style={{
                                padding: "24px",
                                textAlign: "center",
                                border: "1px dashed #ccc",
                                borderRadius: "8px",
                                marginTop: "16px",
                            }}
                        >
                            <h3>No matching findings</h3>

                            <p>
                                No findings match the selected severity
                                and category filters.
                            </p>

                            <button
                                type="button"
                                onClick={() => {
                                    setReviewSeverityFilter("ALL");
                                    setReviewCategoryFilter("ALL");
                                }}
                            >
                                Reset Filters
                            </button>
                        </div>
                    ) : (
                        filteredReviewFindings.map(({ finding, originalIndex: index }) => {
                            const severity = String(finding.severity || "UNKNOWN")
                                .trim()
                                .toUpperCase();

                            const severityStyle =
                                reviewSeverityStyles[severity] ||
                                reviewSeverityStyles.UNKNOWN;

                            return (
                                <div
                                    key={index}
                                    style={{
                                        marginBottom: "18px",
                                        padding: "20px",
                                        border: "1px solid #ddd",
                                        borderLeft: `5px solid ${severityStyle.color}`,
                                        borderRadius: "10px",
                                        overflowWrap: "anywhere",
                                    }}
                                >
                                    {/* Finding Header */}
                                    <div
                                        style={{
                                            display: "flex",
                                            alignItems: "center",
                                            flexWrap: "wrap",
                                            gap: "10px",
                                            marginBottom: "12px",
                                        }}
                                    >
                <span
                    style={{
                        padding: "5px 12px",
                        borderRadius: "6px",
                        fontSize: "12px",
                        fontWeight: "bold",
                        color: severityStyle.color,
                        backgroundColor:
                        severityStyle.background,
                    }}
                >
                    {severity}
                </span>

                                        <span
                                            style={{
                                                fontSize: "12px",
                                                fontWeight: "bold",
                                                color: "#475569",
                                            }}
                                        >
                    {finding.category || "UNKNOWN"}
                </span>

                                        <span
                                            style={{
                                                marginLeft: "auto",
                                                fontSize: "12px",
                                                color: "#64748b",
                                            }}
                                        >
                    Finding #{index + 1}
                </span>
                                    </div>

                                    {/* Finding Title */}
                                    <h3 style={{ margin: "8px 0" }}>
                                        {finding.title || "Untitled finding"}
                                    </h3>

                                    {/* File Information */}
                                    <div
                                        style={{
                                            display: "flex",
                                            flexWrap: "wrap",
                                            gap: "16px",
                                            fontSize: "13px",
                                            color: "#64748b",
                                            marginBottom: "16px",
                                        }}
                                    >
                <span>
                    📄 {finding.fileName || "Not specified"}
                </span>

                                        <span>
                    Line: {finding.lineNumber ?? "Not specified"}
                </span>
                                    </div>

                                    <hr
                                        style={{
                                            border: "none",
                                            borderTop: "1px solid #ddd",
                                        }}
                                    />

                                    {/* Code Evidence */}
                                    {finding.evidence && (
                                        <div style={{ marginTop: "16px" }}>
                                            <strong>Code Evidence</strong>

                                            <pre
                                                style={{
                                                    backgroundColor: "#f3f4f6",
                                                    color: "#1f2937",
                                                    padding: "12px",
                                                    borderRadius: "6px",
                                                    overflowX: "auto",
                                                    whiteSpace: "pre-wrap",
                                                    overflowWrap: "anywhere",
                                                    fontSize: "13px",
                                                }}
                                            >
                        {finding.evidence}
                    </pre>
                                        </div>
                                    )}

                                    {/* Explanation */}
                                    <div style={{ marginTop: "16px" }}>
                                        <strong>Explanation</strong>

                                        <p style={{ lineHeight: "1.6" }}>
                                            {finding.explanation ||
                                                "No explanation provided."}
                                        </p>
                                    </div>

                                    {/* Recommendation */}
                                    <div style={{ marginTop: "16px" }}>
                                        <strong>Recommendation</strong>

                                        <p style={{ lineHeight: "1.6" }}>
                                            {finding.recommendation ||
                                                "No recommendation provided."}
                                        </p>
                                    </div>
                                    {/* Suggested Code */}
                                    {typeof finding.suggestedCode === "string" &&
                                        finding.suggestedCode.trim() && (
                                            <div style={{ marginTop: "20px" }}>
                                                <div
                                                    style={{
                                                        display: "flex",
                                                        alignItems: "center",
                                                        justifyContent: "space-between",
                                                        flexWrap: "wrap",
                                                        gap: "10px",
                                                        marginBottom: "10px",
                                                    }}
                                                >
                                                    <strong>Suggested Code</strong>

                                                    <button
                                                        type="button"
                                                        onClick={() =>
                                                            handleCopySuggestedCode(
                                                                finding.suggestedCode,
                                                                index
                                                            )
                                                        }
                                                        style={{
                                                            padding: "7px 14px",
                                                            border: "1px solid #d1d5db",
                                                            borderRadius: "6px",
                                                            backgroundColor:
                                                                copiedReviewFinding === index
                                                                    ? "#dcfce7"
                                                                    : "#f9fafb",
                                                            color:
                                                                copiedReviewFinding === index
                                                                    ? "#15803d"
                                                                    : "#374151",
                                                            cursor: "pointer",
                                                            fontSize: "13px",
                                                        }}
                                                    >
                                                        {copiedReviewFinding === index
                                                            ? "✓ Copied!"
                                                            : "📋 Copy Code"}
                                                    </button>
                                                </div>

                                                <pre
                                                    style={{
                                                        backgroundColor: "#111827",
                                                        color: "#e2e8f0",
                                                        padding: "16px",
                                                        borderRadius: "8px",
                                                        overflowX: "auto",
                                                        whiteSpace: "pre",
                                                        fontSize: "13px",
                                                        lineHeight: "1.6",
                                                        textAlign: "left",
                                                    }}
                                                >
                <code>{finding.suggestedCode}</code>
            </pre>

                                                <p
                                                    style={{
                                                        fontSize: "12px",
                                                        color: "#64748b",
                                                    }}
                                                >
                                                    AI-generated suggestion. Review and test
                                                    before applying it to your project.
                                                </p>
                                            </div>
                                        )}
                                </div>
                            );
                        })
                    )}
                </section>
            )}
            {/* Code-based modes */}
            {(mode === "debug" ||
                mode === "explain" ||
                mode === "review" ||
                mode === "modify" ||
                mode === "patch" ||
                mode === "docs") && (
                <div
                    style={{
                        marginBottom: "20px",
                    }}
                >
                    {mode === "review" && (
                        <div style={{ marginBottom: "16px" }}>
                            <label htmlFor="review-input-type">Review input method</label>
                            <select id="review-input-type" value={reviewInputType} disabled={loading}
                                    onChange={event => {
                                        updateParams({
                                            reviewType: event.target.value
                                        });
                                        setReviewFiles([]);
                                        setError("");
                                    }}
                                    style={{ display: "block", padding: "10px", marginTop: "6px" }}>
                                <option value="code">Paste Code</option>
                                <option value="file">Upload Single File</option>
                                <option value="multiple">Upload Multiple Files</option>
                                <option value="archive">Upload ZIP Archive</option>
                            </select>
                            {reviewInputType !== "code" && (
                                <div style={{ marginTop: "12px" }}>
                                    <input
                                        key={reviewInputType}
                                        type="file" aria-label="Select review files" disabled={loading}
                                           multiple={reviewInputType === "multiple"}
                                           accept={reviewInputType === "archive" ? ".zip" : REVIEW_EXTENSIONS.map(ext => `.${ext}`).join(",")}
                                           onChange={handleReviewFileSelection} />
                                    <p>{reviewInputType === "archive" ? "Maximum 10 MB ZIP" : reviewInputType === "multiple" ? "Maximum 20 files, 1 MB each, 10 MB total" : "Maximum 1 MB"}</p>
                                    {reviewFiles.map((file, index) => (
                                        <div key={`${file.name}-${index}`} style={{ marginBottom: "6px" }}>
                                            {file.name} ({(file.size / 1024).toFixed(1)} KB){" "}
                                            <button type="button" disabled={loading} onClick={() => { setReviewFiles(previous => previous.filter((_, i) => i !== index)); setError(""); }}>Remove</button>
                                        </div>
                                    ))}
                                </div>
                            )}
                        </div>
                    )}
                    {(mode !== "review" || reviewInputType === "code") && (<>
                        <label
                            htmlFor="language"
                            style={{
                                display: "block",
                                marginBottom: "6px",
                                fontWeight: "bold",
                            }}
                        >
                            Programming Language
                        </label>

                        <select
                            id="language"
                            value={language}
                            onChange={event =>
                                updateParams({
                                    language: event.target.value
                                })
                            }
                            disabled={loading}
                            style={{
                                padding: "10px",
                                fontSize: "15px",
                                marginBottom: "16px",
                            }}
                        >
                            <option value="Java">Java</option>
                            <option value="Spring Boot">Spring Boot</option>
                            <option value="JavaScript">JavaScript</option>
                            <option value="React">React</option>
                            <option value="Python">Python</option>
                            <option value="SQL">SQL</option>
                        </select>

                        {mode === "explain" && (
                            <>
                                <label
                                    htmlFor="explanationLevel"
                                    style={{
                                        display: "block",
                                        marginBottom: "6px",
                                        fontWeight: "bold",
                                    }}
                                >
                                    Explanation Level
                                </label>

                                <select
                                    id="explanationLevel"
                                    value={explanationLevel}
                                    onChange={event =>
                                        updateParams({
                                            level: event.target.value
                                        })
                                    }
                                    disabled={loading}
                                    style={{
                                        padding: "10px",
                                        fontSize: "15px",
                                        marginBottom: "16px",
                                    }}
                                >
                                    <option value="Beginner">Beginner</option>
                                    <option value="Intermediate">
                                        Intermediate
                                    </option>
                                    <option value="Advanced">Advanced</option>
                                </select>
                            </>
                        )}

                        <label
                            htmlFor="code"
                            style={{
                                display: "block",
                                marginBottom: "6px",
                                fontWeight: "bold",
                            }}
                        >
                            Code
                        </label>

                        <textarea
                            id="code"
                            value={code}
                            onChange={(event) =>
                                setCode(event.target.value)
                            }
                            placeholder={
                                mode === "review"
                                    ? "Paste the code you want the AI to review..."
                                    : mode === "explain"
                                        ? "Paste the code you want the AI to explain..."
                                        : mode === "docs"
                                            ? "Optional: paste source code or project details to document..."
                                            : "Paste your code here..."
                            }
                            rows={14}
                            disabled={loading}
                            style={{
                                width: "100%",
                                padding: "12px",
                                fontSize: "14px",
                                fontFamily: "monospace",
                                resize: "vertical",
                                boxSizing: "border-box",
                                marginBottom: "16px",
                            }}
                        />

                        {mode === "debug"
                            ? renderCharacterCounter(
                                code.length + errorDetails.length,
                                MAX_USER_INPUT_CHARS,
                                "Code + error details"
                            )
                            : renderCharacterCounter(
                                code.length,
                                mode === "review" ? 100000 : MAX_USER_INPUT_CHARS,
                                "Code"
                            )}
                    </>)}

                    {(mode === "modify" || mode === "patch" || mode === "docs") && (
                        <>
                            <label
                                htmlFor="modificationInstructions"
                                style={{
                                    display: "block",
                                    marginBottom: "6px",
                                    fontWeight: "bold",
                                }}
                            >
                                {mode === "docs" ? "Documentation Request" : "Requested Changes"}
                            </label>
                            <textarea
                                id="modificationInstructions"
                                value={modificationInstructions}
                                onChange={(event) => setModificationInstructions(event.target.value)}
                                placeholder={mode === "docs" ? "e.g. Generate a README, document these API endpoints, or add JavaDoc comments..." : "Describe the changes you want, e.g. add validation, refactor this method, or improve error handling..."}
                                rows={5}
                                disabled={loading}
                                style={{
                                    width: "100%",
                                    padding: "12px",
                                    fontSize: "14px",
                                    resize: "vertical",
                                    boxSizing: "border-box",
                                }}
                            />
                            {renderCharacterCounter(
                                code.length + modificationInstructions.length,
                                MAX_USER_INPUT_CHARS,
                                "Code + instructions"
                            )}
                        </>
                    )}

                    {mode === "debug" && (
                        <>
                            <label
                                htmlFor="errorDetails"
                                style={{
                                    display: "block",
                                    marginBottom: "6px",
                                    fontWeight: "bold",
                                }}
                            >
                                Error / Problem
                            </label>

                            <textarea
                                id="errorDetails"
                                value={errorDetails}
                                onChange={(event) =>
                                    setErrorDetails(event.target.value)
                                }
                                placeholder="Paste the error message or describe the problem..."
                                rows={6}
                                disabled={loading}
                                style={{
                                    width: "100%",
                                    padding: "12px",
                                    fontSize: "14px",
                                    fontFamily: "monospace",
                                    resize: "vertical",
                                    boxSizing: "border-box",
                                }}
                            />
                        </>
                    )}
                </div>
            )}

            {/* Normal Chat / Code Input */}
            {mode !== "debug" &&
                mode !== "explain" &&
                mode !== "review" &&
                mode !== "modify" &&
                mode !== "patch" &&
                mode !== "docs" && (
                    <form onSubmit={handleSubmit}>
                        <textarea
                            value={message}
                            onChange={(event) =>
                                setMessage(event.target.value)
                            }
                            placeholder={
                                mode === "code"
                                    ? "Example: Create a Spring Boot REST API for managing employees..."
                                    : "Ask something like: Explain REST APIs in simple terms..."
                            }
                            rows={7}
                            style={{
                                width: "100%",
                                padding: "12px",
                                fontSize: "16px",
                                resize: "vertical",
                                boxSizing: "border-box",
                            }}
                            disabled={loading}
                        />

                        {renderCharacterCounter(
                            message.length,
                            MAX_USER_INPUT_CHARS,
                            mode === "code" ? "Requirement" : "Prompt"
                        )}

                        <button
                            type="submit"
                            disabled={isSubmitDisabled}
                            style={{
                                marginTop: "12px",
                                padding: "10px 18px",
                                cursor: isSubmitDisabled
                                    ? "not-allowed"
                                    : "pointer",
                            }}
                        >
                            {loading
                                ? mode === "code"
                                    ? "Generating..."
                                    : "Thinking..."
                                : mode === "code"
                                    ? "Generate Code"
                                    : "Ask AI"}
                        </button>
                    </form>
                )}

            {/* Code-based Submit */}
            {(mode === "debug" ||
                mode === "explain" ||
                mode === "review" ||
                mode === "modify" ||
                mode === "patch" ||
                mode === "docs") && (
                <button
                    type="button"
                    onClick={
                        mode === "review"
                            ? handleCodeReview
                            : handleSubmit
                    }
                    disabled={isSubmitDisabled}
                    style={{
                        marginTop: "12px",
                        padding: "10px 18px",
                        cursor: isSubmitDisabled
                            ? "not-allowed"
                            : "pointer",
                    }}
                >
                    {loading
                        ? mode === "docs"
                            ? "Generating Documentation..."
                            : mode === "modify" || mode === "patch"
                                ? mode === "patch"
                                    ? "Generating Patch..."
                                    : "Modifying Code..."
                                : mode === "debug"
                                    ? "Debugging..."
                                    : mode === "explain"
                                        ? "Explaining..."
                                        : "Reviewing..."
                        : mode === "docs"
                            ? "Generate Documentation"
                            : mode === "modify" || mode === "patch"
                                ? mode === "patch"
                                    ? "Generate Patch"
                                    : "Modify Code"
                                : mode === "debug"
                                    ? "Debug Code"
                                    : mode === "explain"
                                        ? "Explain Code"
                                        : "Review Code"}
                </button>
            )}

            {/* Loading */}
            {loading && (
                <div
                    style={{
                        marginTop: "20px",
                        padding: "12px",
                        borderRadius: "8px",
                        backgroundColor: "#f5f5f5",
                    }}
                >
                    {mode === "docs"
                        ? "Generating technical documentation..."
                        : mode === "patch"
                            ? "Generating a unified diff patch..."
                            : mode === "modify"
                                ? "Applying your requested changes..."
                                : mode === "debug"
                                    ? "Analyzing and debugging your code..."
                                    : mode === "explain"
                                        ? "Analyzing and explaining your code..."
                                        : mode === "review"
                                            ? "Reviewing your code..."
                                            : mode === "code"
                                                ? "Generating code..."
                                                : "AI Assistant is thinking..."}
                    <button
                        type="button"
                        onClick={handleCancelRequest}
                        style={{
                            display: "block",
                            marginTop: "10px",
                            padding: "8px 14px",
                            cursor: "pointer",
                        }}
                    >
                        Cancel Request
                    </button>
                </div>
            )}

            {/* Error */}
            {error && (
                <div
                    style={{
                        marginTop: "20px",
                        padding: "12px",
                        border: "1px solid #f00",
                        borderRadius: "8px",
                    }}
                >
                    <strong>Error:</strong> {error}
                    {lastFailedRequest.current && (
                        <button
                            type="button"
                            onClick={handleRetry}
                            disabled={loading}
                            style={{
                                display: "block",
                                marginTop: "10px",
                                padding: "8px 14px",
                                cursor: loading ? "not-allowed" : "pointer",
                            }}
                        >
                            {loading ? "Retrying..." : "Retry Request"}
                        </button>
                    )}
                </div>
            )}
        </div>
    );
}

export default AIAssistant;

