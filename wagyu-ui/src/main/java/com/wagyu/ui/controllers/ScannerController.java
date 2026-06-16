package com.wagyu.ui.controllers;

import com.wagyu.scanner.ScannerEngine;
import com.wagyu.scanner.checks.VulnerabilityCheck;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class ScannerController {

    @FXML private TextField  scanTarget;
    @FXML private CheckBox   checkSql, checkXss, checkTraversal, checkCmd;
    @FXML private CheckBox   checkSsrf, checkXxe, checkSsti, checkOpen;
    @FXML private ComboBox<String> scanProfile;
    @FXML private TreeView<String> siteMap;
    @FXML private TableView<VulnerabilityCheck.CheckResult> findingsTable;
    @FXML private Label      scanStatus;
    @FXML private ProgressBar scanProgress;
    @FXML private Label      scanStats;
    @FXML private Label      crawlCount;
    @FXML private Label      findingsBadge;
    @FXML private Label      rpsLabel;
    @FXML private Label      scanElapsed;

    @Autowired private ScannerEngine scannerEngine;

    @FXML
    public void initialize() {
        findingsTable.setItems(FXCollections.observableArrayList());
        if (scanProfile != null)
            scanProfile.setItems(FXCollections.observableArrayList(
                    "Full Scan", "Passive Only", "Active Light", "Custom"));
    }

    @FXML
    private void startScan() {
        String target = scanTarget.getText();
        if (target == null || target.isEmpty()) return;

        scanStatus.setText("Scanning…");
        if (scanProgress != null) scanProgress.setProgress(-1);

        com.wagyu.core.model.HttpRequest request = com.wagyu.core.model.HttpRequest.builder()
                .method(com.wagyu.core.model.HttpMethod.parse("GET " + target + " HTTP/1.1"))
                .build();

        com.wagyu.core.model.HttpResponse response = com.wagyu.core.model.HttpResponse.builder()
                .statusCode(200).body("".getBytes()).build();

        scannerEngine.scan(request, response).thenAccept(result -> {
            Platform.runLater(() -> {
                if (scanProgress != null) scanProgress.setProgress(1.0);
                scanStatus.setText("Scan complete");
                findingsTable.setItems(FXCollections.observableList(result.findings()));
                int count = result.getVulnerabilityCount();
                if (scanStats != null) scanStats.setText(count + " findings");
                if (findingsBadge != null) findingsBadge.setText(count + " findings");
            });
        });
    }

    @FXML
    private void stopScan() {
        scannerEngine.stopScan();
        if (scanStatus != null)  scanStatus.setText("Scan stopped");
        if (scanProgress != null) scanProgress.setProgress(0);
    }

    // ── Stub FXML handlers ────────────────────────────────────
    @FXML private void configureScan()   { /* TODO: scan settings dialog */ }
    @FXML private void exportFindings()  { /* TODO: export to CSV/JSON */ }
    @FXML private void clearFindings()   {
        if (findingsTable != null) findingsTable.getItems().clear();
        if (findingsBadge != null) findingsBadge.setText("0 findings");
        if (scanStats != null)     scanStats.setText("0 / 0 URLs");
    }
}
