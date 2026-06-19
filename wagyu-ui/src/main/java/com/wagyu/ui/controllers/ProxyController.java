package com.wagyu.ui.controllers;

import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.proxy.handler.ProxyServer;
import com.wagyu.proxy.intercept.InterceptManager;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.List;

@Component
public class ProxyController {

    /* ── FXML bindings ───────────────────────────────────── */
    @FXML private HBox  interceptBanner;
    @FXML private Label interceptedUrl;

    @FXML private TextField histFilter;
    @FXML private Label     histCount;

    @FXML private TableView<ProxyTransaction>      historyTable;
    @FXML private TableColumn<ProxyTransaction, String> colMethod;
    @FXML private TableColumn<ProxyTransaction, String> colStatus;
    @FXML private TableColumn<ProxyTransaction, String> colHost;
    @FXML private TableColumn<ProxyTransaction, String> colPath;
    @FXML private TableColumn<ProxyTransaction, String> colLen;

    @FXML private TextArea requestEditor;
    @FXML private TextArea responseViewer;
    @FXML private Label    respStatusBadge;
    @FXML private Label    respTimeBadge;

    /* ── Spring beans ────────────────────────────────────── */
    @Autowired private ProxyServer      proxyServer;
    @Autowired private InterceptManager interceptManager;
    @Autowired private RepeaterController repeaterController;
    @Autowired private MainController mainController;

    /* ── State ───────────────────────────────────────────── */
    private final ObservableList<ProxyTransaction> allTx = FXCollections.observableArrayList();
    private FilteredList<ProxyTransaction>         filtered;
    private ProxyTransaction currentIntercepted = null;

    /* ── Init ─────────────────────────────────────────────── */
    @FXML
    public void initialize() {
        /* -- Table columns -- */
        colMethod.setCellValueFactory(c ->
                new SimpleStringProperty(safeMethod(c.getValue())));
        colMethod.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle(switch (item) {
                    case "POST"   -> "-fx-text-fill:#e8a030; -fx-font-weight:bold;";
                    case "PUT"    -> "-fx-text-fill:#4e9ded; -fx-font-weight:bold;";
                    case "DELETE" -> "-fx-text-fill:#e74c3c; -fx-font-weight:bold;";
                    case "PATCH"  -> "-fx-text-fill:#9b59b6; -fx-font-weight:bold;";
                    default       -> "-fx-text-fill:#3ddc84; -fx-font-weight:bold;";
                });
            }
        });

        colStatus.setCellValueFactory(c -> new SimpleStringProperty(safeStatus(c.getValue())));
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
                } catch (NumberFormatException e) { setStyle("-fx-text-fill:#4a5578;"); }
            }
        });

        colHost.setCellValueFactory(c -> new SimpleStringProperty(safeHost(c.getValue())));
        colPath.setCellValueFactory(c -> new SimpleStringProperty(safePath(c.getValue())));
        colLen.setCellValueFactory(c -> new SimpleStringProperty(safeLen(c.getValue())));

        /* -- Filtered list -- */
        filtered = new FilteredList<>(allTx, p -> true);
        historyTable.setItems(filtered);

        histFilter.textProperty().addListener((obs, old, val) -> {
            String lo = val == null ? "" : val.toLowerCase();
            filtered.setPredicate(t ->
                lo.isEmpty()
                || safeHost(t).toLowerCase().contains(lo)
                || safePath(t).toLowerCase().contains(lo)
                || safeMethod(t).toLowerCase().contains(lo));
        });

        /* -- Row selection → display -- */
        historyTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, neo) -> { if (neo != null) displayTransaction(neo); });

        /* -- Intercept banner hidden by default -- */
        interceptBanner.setVisible(false);
        interceptBanner.setManaged(false);

        /* -- Wire proxy listener (filter out CONNECT tunnel requests) -- */
        proxyServer.addTransactionListener(t -> Platform.runLater(() -> {
            // Skip CONNECT requests — they are tunnel setup, not actual content
            if ("CONNECT".equalsIgnoreCase(safeMethod(t))) return;

            allTx.add(0, t);
            histCount.setText(allTx.size() + " req");

            if (interceptManager.isInterceptEnabled()) {
                showInterceptBanner(t);
            } else {
                if (historyTable.getSelectionModel().isEmpty())
                    displayTransaction(t);
            }
        }));
    }

    /* ── Display helpers ─────────────────────────────────── */
    private void displayTransaction(ProxyTransaction t) {
        /* Request */
        StringBuilder req = new StringBuilder();
        if (t.getRequest() != null && t.getRequest().getMethod() != null) {
            req.append(safeMethod(t)).append(" ")
               .append(safeUri(t)).append(" HTTP/1.1\n");
        }
        if (t.getRequest() != null && t.getRequest().getHeaders() != null)
            t.getRequest().getHeaders().forEach(h -> req.append(h).append("\n"));
        req.append("\n");
        if (t.getRequest() != null && t.getRequest().getBodyAsString() != null)
            req.append(t.getRequest().getBodyAsString());

        Platform.runLater(() -> requestEditor.setText(req.toString()));

        /* Response */
        if (t.hasResponse()) {
            int sc = t.getResponse().getStatusCode();
            StringBuilder resp = new StringBuilder();
            resp.append("HTTP/1.1 ").append(sc).append("\n");
            if (t.getResponse().getHeaders() != null)
                t.getResponse().getHeaders().forEach(h -> resp.append(h).append("\n"));
            resp.append("\n");
            if (t.getResponse().getBodyAsString() != null)
                resp.append(t.getResponse().getBodyAsString());

            String color = sc < 300 ? "#3ddc84" : sc < 400 ? "#e8a030" : "#e74c3c";
            Platform.runLater(() -> {
                responseViewer.setText(resp.toString());
                respStatusBadge.setText("HTTP " + sc);
                respStatusBadge.setStyle("-fx-text-fill:" + color + "; -fx-font-weight:bold;");
                long ms = t.getResponseTimeMs();
                respTimeBadge.setText(ms > 0 ? ms + " ms" : "");
            });
        }
    }

    /* ── Intercept banner ─────────────────────────────────── */
    private void showInterceptBanner(ProxyTransaction t) {
        currentIntercepted = t;
        Platform.runLater(() -> {
            int qSize = interceptManager.getInterceptedQueue().size();
            String prefix = qSize > 1 ? "[" + qSize + " pendentes] " : "";
            interceptedUrl.setText(prefix + safeMethod(t) + "  " + safeHost(t) + safePath(t));
            
            interceptBanner.setVisible(true);
            interceptBanner.setManaged(true);
            requestEditor.getStyleClass().add("intercepted");
            displayTransaction(t);
        });
    }

    private void showNextIntercepted() {
        Platform.runLater(() -> {
            List<ProxyTransaction> queue = interceptManager.getInterceptedQueue();
            if (queue.isEmpty()) {
                interceptBanner.setVisible(false);
                interceptBanner.setManaged(false);
                requestEditor.getStyleClass().remove("intercepted");
                currentIntercepted = null;
            } else {
                showInterceptBanner(queue.get(0));
            }
        });
    }

    @FXML
    private void forwardIntercepted() {
        if (currentIntercepted != null) {
            String raw = requestEditor.getText();
            if (raw != null && !raw.isBlank()) {
                try {
                    com.wagyu.core.model.HttpRequest modifiedReq = parseRawRequest(raw);
                    interceptManager.modifyAndForward(currentIntercepted, modifiedReq);
                } catch (Exception e) {
                    // Fallback to original if parsing fails
                    interceptManager.forwardRequest(currentIntercepted);
                }
            } else {
                interceptManager.forwardRequest(currentIntercepted);
            }
        }
        showNextIntercepted();
    }

    @FXML
    private void forwardAllIntercepted() {
        interceptManager.forwardAll();
        showNextIntercepted();
    }

    @FXML
    private void dropIntercepted() {
        if (currentIntercepted != null)
            interceptManager.dropRequest(currentIntercepted);
        showNextIntercepted();
    }

    /* ── Toolbar actions ─────────────────────────────────── */
    @FXML private void clearHistory() { allTx.clear(); histCount.setText("0 req"); }

    @FXML private void copyRequest() {
        putClipboard(requestEditor.getText());
    }

    @FXML private void copyResponse() {
        putClipboard(responseViewer.getText());
    }

    @FXML private void prettyRequest() { /* TODO: JSON/XML pretty-print */ }

    @FXML
    private void sendToRepeater() {
        ProxyTransaction t = historyTable.getSelectionModel().getSelectedItem();
        if (t != null) {
            String raw = reqToString(t.getRequest());
            repeaterController.loadRequest(t, raw);
            mainController.switchToRepeaterTab();
        }
    }

    /* ── Util ─────────────────────────────────────────────── */
    public static String reqToString(com.wagyu.core.model.HttpRequest req) {
        if (req == null) return "";
        StringBuilder reqStr = new StringBuilder();
        if (req.getMethod() != null) {
            reqStr.append(req.getMethod().getName()).append(" ");
            reqStr.append(req.getMethod().getUri()).append(" HTTP/1.1\n");
        }
        if (req.getHeaders() != null) {
            req.getHeaders().forEach(h -> reqStr.append(h.getName()).append(": ").append(h.getValue()).append("\n"));
        }
        reqStr.append("\n");
        if (req.getBody() != null) {
            reqStr.append(new String(req.getBody(), java.nio.charset.StandardCharsets.UTF_8));
        }
        return reqStr.toString();
    }

    private void putClipboard(String text) {
        if (text == null || text.isBlank()) return;
        ClipboardContent cc = new ClipboardContent();
        cc.putString(text);
        Clipboard.getSystemClipboard().setContent(cc);
    }

    private String safeMethod(ProxyTransaction t) {
        if (t.getRequest() == null || t.getRequest().getMethod() == null) return "?";
        return nvl(t.getRequest().getMethod().getName(), "?");
    }

    private String safeUri(ProxyTransaction t) {
        if (t.getRequest() == null || t.getRequest().getMethod() == null) return "";
        return nvl(t.getRequest().getMethod().getUri(), "");
    }

    private String safeHost(ProxyTransaction t) {
        try {
            String uri = safeUri(t);
            return new URI(uri).getHost();
        } catch (Exception e) { return safeUri(t).split("/")[0]; }
    }

    private String safePath(ProxyTransaction t) {
        try {
            URI u = new URI(safeUri(t));
            String path = nvl(u.getPath(), "/");
            return u.getQuery() != null ? path + "?" + u.getQuery() : path;
        } catch (Exception e) { return safeUri(t); }
    }

    private String safeStatus(ProxyTransaction t) {
        return t.hasResponse() ? String.valueOf(t.getResponse().getStatusCode()) : "—";
    }

    private String safeLen(ProxyTransaction t) {
        if (!t.hasResponse() || t.getResponse().getBody() == null) return "—";
        int len = t.getResponse().getBody().length;
        return len >= 1024 ? (len / 1024) + " KB" : len + " B";
    }

    private com.wagyu.core.model.HttpRequest parseRawRequest(String raw) {
        String[] parts = raw.split("\n\n", 2);
        String headPart = parts[0];
        byte[] body = parts.length > 1 ? parts[1].getBytes(java.nio.charset.StandardCharsets.UTF_8) : null;
        
        String[] lines = headPart.split("\n");
        String reqLine = lines[0].trim();
        java.util.List<com.wagyu.core.model.HttpHeader> headers = new java.util.ArrayList<>();
        
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                com.wagyu.core.model.HttpHeader h = com.wagyu.core.model.HttpHeader.parse(lines[i].trim());
                if (h != null) headers.add(h);
            }
        }
        
        return com.wagyu.core.model.HttpRequest.builder()
                .method(com.wagyu.core.model.HttpMethod.parse(reqLine))
                .headers(headers)
                .body(body)
                .build();
    }

    private String nvl(String s, String fallback) { return s != null ? s : fallback; }
}
