package com.wagyu.ui.controllers;

import com.wagyu.collaborator.CollaboratorServer;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class CollaboratorController {

    @FXML private TextField  payloadField;
    @FXML private TableView<CollaboratorServer.Interaction> interactionsTable;
    @FXML private Label      serverStatus;
    @FXML private Label      interactionCount;
    @FXML private Label      serverAddress;
    @FXML private Label      dnsPort;
    @FXML private Label      httpPort;
    @FXML private ComboBox<String> interactionFilter;
    @FXML private TextArea   interactionDetail;

    @Autowired private CollaboratorServer collaboratorServer;

    private final ObservableList<CollaboratorServer.Interaction> interactions = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        interactionsTable.setItems(interactions);
        if (interactionFilter != null)
            interactionFilter.setItems(FXCollections.observableArrayList("All", "DNS", "HTTP", "SMTP"));

        // Show interaction detail on selection
        if (interactionsTable != null && interactionDetail != null) {
            interactionsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, neo) -> {
                if (neo != null) {
                    interactionDetail.setText(
                            "Type:    " + neo.type() + "\n" +
                            "From:    " + neo.sourceIp() + "\n" +
                            "Data:    " + neo.data() + "\n"
                    );
                }
            });
        }
    }

    @FXML
    private void startServer() {
        try {
            collaboratorServer.start();
            if (serverStatus != null)
                serverStatus.setText("Server: Running");
            if (serverStatus != null)
                serverStatus.setStyle("-fx-text-fill:#3ddc84; -fx-font-weight:bold;");
        } catch (Exception e) {
            if (serverStatus != null)
                serverStatus.setText("Error: " + e.getMessage());
        }
    }

    @FXML
    private void stopServer() {
        collaboratorServer.stop();
        if (serverStatus != null) {
            serverStatus.setText("Server: Stopped");
            serverStatus.setStyle("-fx-text-fill:#e74c3c; -fx-font-weight:bold;");
        }
    }

    @FXML
    private void generatePayload() {
        String payload = collaboratorServer.generatePayload();
        if (payloadField != null) payloadField.setText(payload);
    }

    @FXML
    private void copyPayload() {
        if (payloadField == null || payloadField.getText().isEmpty()) return;
        ClipboardContent content = new ClipboardContent();
        content.putString(payloadField.getText());
        Clipboard.getSystemClipboard().setContent(content);
    }

    @FXML
    private void pollInteractions() {
        interactions.setAll(collaboratorServer.getInteractions());
        if (interactionCount != null)
            interactionCount.setText(interactions.size() + " interactions");
    }

    @FXML
    private void clearInteractions() {
        collaboratorServer.clearInteractions();
        interactions.clear();
        if (interactionCount != null) interactionCount.setText("0 interactions");
        if (interactionDetail != null) interactionDetail.clear();
    }

    // ── Stub FXML handlers ────────────────────────────────────
    @FXML private void exportInteractions()   { /* TODO: export to file */ }
    @FXML private void copyInteractionRaw()   {
        if (interactionDetail != null && !interactionDetail.getText().isEmpty()) {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(interactionDetail.getText());
            Clipboard.getSystemClipboard().setContent(cc);
        }
    }
}
