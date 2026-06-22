package com.wagyu.ui.model;

import javafx.beans.property.*;

public class ScopeEntry {
    private final StringProperty asset = new SimpleStringProperty();
    private final StringProperty type = new SimpleStringProperty();
    private final StringProperty status = new SimpleStringProperty();
    private final StringProperty notes = new SimpleStringProperty();
    private final BooleanProperty testable = new SimpleBooleanProperty(true);

    public ScopeEntry() {}

    public ScopeEntry(String asset, String type, String status, String notes) {
        this.asset.set(asset);
        this.type.set(type);
        this.status.set(status);
        this.notes.set(notes);
    }

    public String getAsset() { return asset.get(); }
    public void setAsset(String asset) { this.asset.set(asset); }
    public StringProperty assetProperty() { return asset; }

    public String getType() { return type.get(); }
    public void setType(String type) { this.type.set(type); }
    public StringProperty typeProperty() { return type; }

    public String getStatus() { return status.get(); }
    public void setStatus(String status) { this.status.set(status); }
    public StringProperty statusProperty() { return status; }

    public String getNotes() { return notes.get(); }
    public void setNotes(String notes) { this.notes.set(notes); }
    public StringProperty notesProperty() { return notes; }

    public boolean isTestable() { return testable.get(); }
    public void setTestable(boolean testable) { this.testable.set(testable); }
    public BooleanProperty testableProperty() { return testable; }
}
