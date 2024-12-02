package com.ibs.ficosota.domino.ficosota_api.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CachableResponse implements Serializable {
    private static final long serialVersionUID = 1L;

    private List<Map<String, String>> data = new ArrayList<>();
    private String status;
    private long timestamp;

    public CachableResponse() {
        this.timestamp = System.currentTimeMillis();
        this.status = "success";
    }

    public CachableResponse(List<Map<String, String>> data) {
        this();
        this.data = new ArrayList<>(data); // Create new ArrayList to ensure serializability
    }

    // Standard getters and setters
    public List<Map<String, String>> getData() {
        return data;
    }

    public void setData(List<Map<String, String>> data) {
        this.data = data != null ? new ArrayList<>(data) : new ArrayList<>();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getTimestamp() {
        return timestamp;
    }
}