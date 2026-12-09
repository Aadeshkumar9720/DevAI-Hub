package com.devaihub.backend.exception;

public class GitHubWebhookRetryException extends RuntimeException {

    public GitHubWebhookRetryException(String message) {
        super(message);
    }

    public GitHubWebhookRetryException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}