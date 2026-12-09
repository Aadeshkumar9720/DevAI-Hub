
const API_BASE_URL = "http://localhost:8080";

const DEFAULT_TIMEOUT_MS = 60000;

export async function apiRequest(endpoint, options = {}) {
    const token = localStorage.getItem("token");

    const controller = new AbortController();
    const timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;

    const callerSignal = options.signal;

    let timedOut = false;
    let callerAborted = false;

    const abortFromCaller = () => {
        callerAborted = true;
        controller.abort();
    };

    if (callerSignal) {
        if (callerSignal.aborted) {
            abortFromCaller();
        } else {
            callerSignal.addEventListener(
                "abort",
                abortFromCaller,
                { once: true }
            );
        }
    }

    const timeoutId = setTimeout(() => {
        timedOut = true;
        controller.abort();
    }, timeoutMs);

    try {
        const {
            timeoutMs: _timeoutMs,
            signal: _signal,
            ...fetchOptions
        } = options;

        const headers = new Headers(options.headers || {});

        // Add authentication when a token exists.
        if (token) {
            headers.set("Authorization", `Bearer ${token}`);
        }

        // FormData must use the browser-generated multipart boundary.
        const isFormData = options.body instanceof FormData;

        if (isFormData) {
            headers.delete("Content-Type");
        } else if (!headers.has("Content-Type")) {
            headers.set("Content-Type", "application/json");
        }

        const response = await fetch(
            `${API_BASE_URL}${endpoint}`,
            {
                ...fetchOptions,
                signal: controller.signal,
                headers,
            }
        );

        const responseText = await response.text();

        let data;

        try {
            data = JSON.parse(responseText);
        } catch {
            data = responseText;
        }

        if (!response.ok) {
            const message =
                typeof data === "string"
                    ? data
                    : data?.message || "API request failed";

            const error = new Error(message);
            error.status = response.status;
            throw error;
        }

        return data;

    } catch (error) {
        if (timedOut) {
            const timeoutError = new Error(
                `Request timed out after ${Math.round(timeoutMs / 1000)} seconds. Please try again.`
            );

            timeoutError.name = "TimeoutError";
            throw timeoutError;
        }

        if (callerAborted) {
            const abortError = new Error("Request was cancelled.");
            abortError.name = "AbortError";
            throw abortError;
        }

        if (error instanceof TypeError) {
            throw new Error(
                "Unable to connect to the server. Check that the backend is running and try again."
            );
        }

        throw error;

    } finally {
        clearTimeout(timeoutId);

        if (callerSignal) {
            callerSignal.removeEventListener(
                "abort",
                abortFromCaller
            );
        }
    }
}
