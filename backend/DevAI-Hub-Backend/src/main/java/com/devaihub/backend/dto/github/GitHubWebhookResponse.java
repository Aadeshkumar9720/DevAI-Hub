package com.devaihub.backend.dto.github;

public class GitHubWebhookResponse {

    private boolean accepted;
    private String event;
    private String deliveryId;
    private String message;

    public GitHubWebhookResponse() {
    }

    public GitHubWebhookResponse(
            boolean accepted,
            String event,
            String deliveryId,
            String message
    ) {
        this.accepted = accepted;
        this.event = event;
        this.deliveryId = deliveryId;
        this.message = message;
    }

    public boolean isAccepted() {
        return accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public String getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(String deliveryId) {
        this.deliveryId = deliveryId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}