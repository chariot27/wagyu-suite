package com.wagyu.ui.controllers;

import com.wagyu.intruder.IntruderEngine;
import com.wagyu.intruder.AttackConfig;
import com.wagyu.intruder.AttackResult;
import com.wagyu.intruder.attack.AttackType;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.intruder.position.PayloadPosition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class IntruderController {

    @FXML private ComboBox<String> attackTypeCombo;
    @FXML private TextField threadCount;
    @FXML private ProgressBar progressBar;
    @FXML private Label progressLabel;
    @FXML private TextArea requestTemplate;
    @FXML private TextArea payloadSet1;
    @FXML private TextArea payloadSet2;
    @FXML private TableView<AttackResult> resultsTable;
    @FXML private javafx.scene.layout.HBox progressRow;

    @Autowired private IntruderEngine intruderEngine;

    @FXML
    public void initialize() {
        attackTypeCombo.setItems(FXCollections.observableArrayList("Sniper", "Battering Ram", "Pitchfork", "Cluster Bomb"));
        attackTypeCombo.getSelectionModel().selectFirst();
    }

    @FXML
    private void startAttack() {
        String template = requestTemplate.getText();
        if (template == null || template.isEmpty()) return;

        AttackType type = switch (attackTypeCombo.getSelectionModel().getSelectedIndex()) {
            case 1 -> AttackType.BATTERING_RAM;
            case 2 -> AttackType.PITCHFORK;
            case 3 -> AttackType.CLUSTER_BOMB;
            default -> AttackType.SNIPER;
        };

        List<PayloadPosition> positions = extractPositions(template);
        List<List<String>> payloadSets = new ArrayList<>();
        payloadSets.add(Arrays.asList(payloadSet1.getText().split("\n")));
        if (payloadSet2.getText() != null && !payloadSet2.getText().isEmpty()) {
            payloadSets.add(Arrays.asList(payloadSet2.getText().split("\n")));
        }

        AttackConfig config = AttackConfig.builder()
                .attackType(type)
                .baseRequest(HttpRequest.createEmpty())
                .positions(positions)
                .payloadSets(payloadSets)
                .threadCount(Integer.parseInt(threadCount.getText()))
                .build();

        progressRow.setVisible(true);
        progressRow.setManaged(true);
        progressBar.setProgress(0);
        progressLabel.setText("Starting...");

        intruderEngine.startAttack(config).thenAccept(result -> {
            Platform.runLater(() -> {
                progressBar.setProgress(1.0);
                progressLabel.setText(result.getCompletedRequests() + "/" + result.getTotalRequests());
            });
        });
    }

    @FXML
    private void stopAttack() {
        intruderEngine.getAttackState("current");
    }

    private List<PayloadPosition> extractPositions(String template) {
        List<PayloadPosition> positions = new ArrayList<>();
        int idx = 0;
        while ((idx = template.indexOf("§", idx)) != -1) {
            int end = template.indexOf("§", idx + 1);
            if (end != -1) {
                positions.add(new PayloadPosition(idx, end));
                idx = end + 1;
            } else break;
        }
        return positions;
    }

    // ── Stub FXML handlers ────────────────────────────────────
    @FXML private void addPayloadMarker()  {
        if (requestTemplate != null) {
            int pos = requestTemplate.getCaretPosition();
            String text = requestTemplate.getText();
            requestTemplate.setText(text.substring(0, pos) + "§" + text.substring(pos));
        }
    }
    @FXML private void autoMark()         { /* TODO: auto-detect injection points */ }
    @FXML private void clearMarkers()     {
        if (requestTemplate != null)
            requestTemplate.setText(requestTemplate.getText().replace("§", ""));
    }
    @FXML private void loadPayloadFile()   { /* TODO: file chooser */ }
    @FXML private void pastePayloads()     {
        if (payloadSet1 != null) {
            String clip = javafx.scene.input.Clipboard.getSystemClipboard().getString();
            if (clip != null) payloadSet1.appendText(clip);
        }
    }
    @FXML private void clearPayloads()     {
        if (payloadSet1 != null) payloadSet1.clear();
        if (payloadSet2 != null) payloadSet2.clear();
    }
    @FXML private void saveResults()       { /* TODO: save to file */ }
    @FXML private void clearResults()      { if (resultsTable != null) resultsTable.getItems().clear(); }
}
