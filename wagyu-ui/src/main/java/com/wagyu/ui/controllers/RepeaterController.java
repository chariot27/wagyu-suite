package com.wagyu.ui.controllers;

import com.wagyu.core.model.HttpMethod;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.repeater.RepeaterEngine;
import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class RepeaterController {

    /* ── FXML bindings ───────────────────────────────────── */
    @FXML private ComboBox<String> methodCombo;
    @FXML private TextField        urlField;
    @FXML private TextArea         rawRequestEditor;
    @FXML private TextArea         responseViewer;
    @FXML private Label            responseStatus;
    @FXML private Label            responseTime;
    @FXML private Label            responseSize;
    @FXML private Label            histCountRep;

    @FXML private TableView<HistoryEntry>             historyTable;
    @FXML private TableColumn<HistoryEntry, Integer>  colNum;
    @FXML private TableColumn<HistoryEntry, String>   colMethod;
    @FXML private TableColumn<HistoryEntry, String>   colUrl;
    @FXML private TableColumn<HistoryEntry, String>   colStatus;
    @FXML private TableColumn<HistoryEntry, String>   colTime;

    /* ── Spring beans ────────────────────────────────────── */
    @Autowired private RepeaterEngine repeaterEngine;

    /* ── State ───────────────────────────────────────────── */
    private final ObservableList<HistoryEntry> history = FXCollections.observableArrayList();
    private int reqSeq = 0;

    /* ── Simple history record ───────────────────────────── */
    public record HistoryEntry(int num, String method, String url,
                               String status, String time, ProxyTransaction tx) {}

    /* ── Init ─────────────────────────────────────────────── */
    @FXML
    public void initialize() {
        /* Method combo */
        methodCombo.setItems(FXCollections.observableArrayList(
                "GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS"));
        methodCombo.getSelectionModel().selectFirst();

        /* Default raw request */
        rawRequestEditor.setText("GET / HTTP/1.1\nHost: example.com\nAccept: */*\n\n");

        /* History table */
        colNum.setCellValueFactory(c ->
                new javafx.beans.property.SimpleObjectProperty<>(c.getValue().num()));
        colMethod.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().method()));
        colMethod.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle(switch (item) {
                    case "POST"   -> "-fx-text-fill:#e8a030; -fx-font-weight:bold;";
                    case "PUT"    -> "-fx-text-fill:#4e9ded; -fx-font-weight:bold;";
                    case "DELETE" -> "-fx-text-fill:#e74c3c; -fx-font-weight:bold;";
                    default       -> "-fx-text-fill:#3ddc84; -fx-font-weight:bold;";
                });
            }
        });
        colUrl.setCellValueFactory(c    -> new SimpleStringProperty(c.getValue().url()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().status()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                try {
                    int sc = Integer.parseInt(item);
                    setStyle(sc < 300 ? "-fx-text-fill:#3ddc84;" :
                             sc < 400 ? "-fx-text-fill:#e8a030;" :
                             sc < 500 ? "-fx-text-fill:#e74c3c;" :
                                        "-fx-text-fill:#9b59b6;");
                } catch (NumberFormatException ex) { setStyle("-fx-text-fill:#4a5578;"); }
            }
        });
        colTime.setCellValueFactory(c   -> new SimpleStringProperty(c.getValue().time()));

        historyTable.setItems(history);

        /* Click on history row → restore request/response */
        historyTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, neo) -> {
                    if (neo == null) return;
                    Platform.runLater(() -> {
                        methodCombo.setValue(neo.method());
                        urlField.setText(neo.url());
                        if (neo.tx() != null && neo.tx().hasResponse()) {
                            StringBuilder resp = new StringBuilder();
                            resp.append("HTTP/1.1 ").append(neo.tx().getResponse().getStatusCode()).append("\n");
                            if (neo.tx().getResponse().getHeaders() != null)
                                neo.tx().getResponse().getHeaders()
                                        .forEach(h -> resp.append(h).append("\n"));
                            resp.append("\n");
                            resp.append(neo.tx().getResponse().getBodyAsString());
                            responseViewer.setText(resp.toString());
                            int sc = neo.tx().getResponse().getStatusCode();
                            String color = sc < 300 ? "#3ddc84" : sc < 400 ? "#e8a030" : "#e74c3c";
                            responseStatus.setText("HTTP " + sc);
                            responseStatus.setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold;");
                        }
                    });
                });
    }

    /* ── Send request ────────────────────────────────────── */
    @FXML
    private void sendRequest() {
        String method = methodCombo.getValue();
        String url    = urlField.getText().trim();
        if (url.isEmpty()) return;

        String raw = rawRequestEditor.getText();
        if (raw == null) raw = "";
        
        List<com.wagyu.core.model.HttpHeader> headers = new ArrayList<>();
        byte[] body = null;
        
        String[] parts = raw.split("\n\n", 2);
        String headPart = parts[0];
        if (parts.length > 1) {
            body = parts[1].getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        
        String[] lines = headPart.split("\n");
        String reqLine = method + " " + url + " HTTP/1.1";
        
        for (int i = 0; i < lines.length; i++) {
            if (i == 0 && (lines[i].startsWith("GET ") || lines[i].startsWith("POST ") || lines[i].startsWith("PUT ") || lines[i].startsWith("DELETE ") || lines[i].startsWith("PATCH "))) {
                reqLine = lines[i]; // Use the request line from the raw editor if present
                continue;
            }
            if (!lines[i].isBlank()) {
                com.wagyu.core.model.HttpHeader h = com.wagyu.core.model.HttpHeader.parse(lines[i].trim());
                if (h != null) headers.add(h);
            }
        }

        /* Build request object */
        HttpRequest req = HttpRequest.builder()
                .method(HttpMethod.parse(reqLine))
                .headers(headers)
                .body(body)
                .build();

        /* Disable URL field while sending */
        urlField.setDisable(true);
        responseViewer.setText("Sending…");
        long start = System.currentTimeMillis();

        repeaterEngine.sendRequest(req).thenAccept(tx -> {
            long ms = System.currentTimeMillis() - start;
            reqSeq++;
            int sc = tx.hasResponse() ? tx.getResponse().getStatusCode() : 0;

            /* Build response display */
            StringBuilder resp = new StringBuilder();
            if (tx.hasResponse()) {
                resp.append("HTTP/1.1 ").append(sc).append("\n");
                if (tx.getResponse().getHeaders() != null)
                    tx.getResponse().getHeaders().forEach(h -> resp.append(h).append("\n"));
                resp.append("\n");
                resp.append(tx.getResponse().getBodyAsString());
            } else {
                resp.append("(no response)");
            }

            String statusStr = sc > 0 ? String.valueOf(sc) : "ERR";
            String timeStr   = ms + " ms";
            String sizeStr   = (tx.hasResponse() && tx.getResponse().getBody() != null)
                    ? tx.getResponse().getBody().length + " B" : "—";
            String color     = sc < 300 ? "#3ddc84" : sc < 400 ? "#e8a030" : "#e74c3c";

            int seqCapture = reqSeq;
            Platform.runLater(() -> {
                urlField.setDisable(false);

                /* Update response pane */
                responseViewer.setText(resp.toString());
                responseStatus.setText("HTTP " + sc);
                responseStatus.setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold;");
                responseTime.setText(timeStr);
                responseSize.setText(sizeStr);

                /* Add to history */
                history.add(0, new HistoryEntry(seqCapture, method, url, statusStr, timeStr, tx));
                histCountRep.setText(history.size() + " requests");
            });
        }).exceptionally(ex -> {
            Platform.runLater(() -> {
                urlField.setDisable(false);
                responseViewer.setText("ERROR: " + ex.getMessage());
                responseStatus.setText("ERR");
                responseStatus.setStyle("-fx-text-fill:#e74c3c; -fx-font-weight:bold;");
            });
            return null;
        });
    }

    /* ── Toolbar actions ─────────────────────────────────── */
    @FXML
    private void copyRequest() {
        putClipboard(rawRequestEditor.getText());
    }

    @FXML
    private void copyResponse() { putClipboard(responseViewer.getText()); }

    @FXML
    private void pasteRequest() {
        String clip = Clipboard.getSystemClipboard().getString();
        if (clip == null || clip.isBlank()) return;
        rawRequestEditor.setText(clip);
    }

    @FXML private void clearRequest()  {
        rawRequestEditor.clear();
    }

    @FXML private void clearRepeater() {
        urlField.clear();
        clearRequest();
        responseViewer.clear();
        responseStatus.setText("");
        responseTime.setText("");
        responseSize.setText("");
    }

    @FXML private void clearHistory()  {
        history.clear();
        histCountRep.setText("0 requests");
        reqSeq = 0;
    }

    public void loadRequest(ProxyTransaction tx, String rawText) {
        Platform.runLater(() -> {
            if (tx.getRequest() != null && tx.getRequest().getMethod() != null) {
                methodCombo.setValue(tx.getRequest().getMethod().getName());
                urlField.setText(tx.getRequest().getMethod().getUri());
            }
            rawRequestEditor.setText(rawText);
        });
    }

    @FXML private void newRepeaterTab()    { /* future: open additional tab */ }

    /* ── Helper ──────────────────────────────────────────── */
    private void putClipboard(String text) {
        if (text == null || text.isBlank()) return;
        ClipboardContent cc = new ClipboardContent();
        cc.putString(text);
        Clipboard.getSystemClipboard().setContent(cc);
    }
}
