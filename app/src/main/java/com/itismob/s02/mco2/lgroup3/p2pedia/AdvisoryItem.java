package com.itismob.s02.mco2.lgroup3.p2pedia;

public class AdvisoryItem {
    private final String source;
    private final String timestamp;
    private final String title;
    private final String details;

    public AdvisoryItem(String source, String timestamp, String title, String details) {
        this.source = source;
        this.timestamp = timestamp;
        this.title = title;
        this.details = details;
    }

    public String getSource() {
        return source;
    }

    public String getTimestamp() {
        return timestamp;
    }

    public String getTitle() {
        return title;
    }

    public String getDetails() {
        return details;
    }
}