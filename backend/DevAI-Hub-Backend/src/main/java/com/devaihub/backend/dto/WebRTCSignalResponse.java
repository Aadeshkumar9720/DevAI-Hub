package com.devaihub.backend.dto;

public class WebRTCSignalResponse {

    private Long meetingId;
    private Long senderId;
    private String senderName;
    private WebRTCSignalRequest.SignalType type;
    private String data;

    public WebRTCSignalResponse(
            Long meetingId,
            Long senderId,
            String senderName,
            WebRTCSignalRequest.SignalType type,
            String data
    ) {
        this.meetingId = meetingId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.type = type;
        this.data = data;
    }

    public Long getMeetingId() {
        return meetingId;
    }

    public Long getSenderId() {
        return senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public WebRTCSignalRequest.SignalType getType() {
        return type;
    }

    public String getData() {
        return data;
    }
}