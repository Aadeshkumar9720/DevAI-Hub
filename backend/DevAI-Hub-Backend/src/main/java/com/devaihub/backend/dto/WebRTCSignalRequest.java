package com.devaihub.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class WebRTCSignalRequest {

    @NotNull(message = "Signal type is required")
    private SignalType type;

    @NotBlank(message = "Signal data is required")
    private String data;

    public enum SignalType {
        READY,
        OFFER,
        ANSWER,
        ICE_CANDIDATE
    }

    public WebRTCSignalRequest() {
    }

    public SignalType getType() {
        return type;
    }

    public void setType(SignalType type) {
        this.type = type;
    }

    public String getData() {
        return data;
    }

    public void setData(String data) {
        this.data = data;
    }
}