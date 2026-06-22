package com.wagyu.ui.model;

import javafx.beans.property.*;

public class ReAnalysisResult {
    private final StringProperty endpoint = new SimpleStringProperty();
    private final StringProperty method = new SimpleStringProperty();
    private final StringProperty responseData = new SimpleStringProperty();
    private final StringProperty timestamp = new SimpleStringProperty();

    public ReAnalysisResult() {}

    public ReAnalysisResult(String endpoint, String method, String responseData) {
        this.endpoint.set(endpoint);
        this.method.set(method);
        this.responseData.set(responseData);
        this.timestamp.set(java.time.Instant.now().toString());
    }

    public String getEndpoint() { return endpoint.get(); }
    public void setEndpoint(String endpoint) { this.endpoint.set(endpoint); }
    public StringProperty endpointProperty() { return endpoint; }

    public String getMethod() { return method.get(); }
    public void setMethod(String method) { this.method.set(method); }
    public StringProperty methodProperty() { return method; }

    public String getResponseData() { return responseData.get(); }
    public void setResponseData(String responseData) { this.responseData.set(responseData); }
    public StringProperty responseDataProperty() { return responseData; }

    public String getTimestamp() { return timestamp.get(); }
    public void setTimestamp(String timestamp) { this.timestamp.set(timestamp); }
    public StringProperty timestampProperty() { return timestamp; }
}
