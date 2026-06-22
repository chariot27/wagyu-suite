package com.wagyu.ui.model;

import javafx.beans.property.*;

public class ScanResult {
    private final StringProperty target = new SimpleStringProperty();
    private final StringProperty command = new SimpleStringProperty();
    private final StringProperty output = new SimpleStringProperty();
    private final StringProperty timestamp = new SimpleStringProperty();

    public ScanResult() {}

    public ScanResult(String target, String command, String output) {
        this.target.set(target);
        this.command.set(command);
        this.output.set(output);
        this.timestamp.set(java.time.Instant.now().toString());
    }

    public String getTarget() { return target.get(); }
    public void setTarget(String target) { this.target.set(target); }
    public StringProperty targetProperty() { return target; }

    public String getCommand() { return command.get(); }
    public void setCommand(String command) { this.command.set(command); }
    public StringProperty commandProperty() { return command; }

    public String getOutput() { return output.get(); }
    public void setOutput(String output) { this.output.set(output); }
    public StringProperty outputProperty() { return output; }

    public String getTimestamp() { return timestamp.get(); }
    public void setTimestamp(String timestamp) { this.timestamp.set(timestamp); }
    public StringProperty timestampProperty() { return timestamp; }
}
