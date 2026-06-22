package com.wagyu.ui.controllers;

import com.wagyu.ui.model.ReAnalysisResult;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.stage.FileChooser;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebHistory;
import javafx.scene.web.WebView;
import org.springframework.stereotype.Component;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class ReverseEngineeringController {

    @FXML private TextField urlField;
    @FXML private WebView webView;
    @FXML private TextField requestFilter;
    @FXML private ListView<String> requestList;
    @FXML private TextArea responseDetail;
    @FXML private TextArea jsEditor;
    @FXML private TextArea storageViewer;
    @FXML private TextArea consoleOutput;
    @FXML private Label reStatus;
    @FXML private Label endpointCount;

    private WebEngine webEngine;
    private final ObservableList<String> allRequests = FXCollections.observableArrayList();
    private final FilteredList<String> filteredRequests = new FilteredList<>(allRequests);
    private final List<ReAnalysisResult> capturedRequests = new ArrayList<>();

    @FXML
    public void initialize() {
        if (java.net.CookieHandler.getDefault() == null) {
            java.net.CookieHandler.setDefault(new java.net.CookieManager());
        }
        webEngine = webView.getEngine();
        webEngine.setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        requestList.setItems(filteredRequests);

        requestFilter.textProperty().addListener((obs, old, val) -> {
            String lower = (val == null) ? "" : val.toLowerCase();
            filteredRequests.setPredicate(s -> lower.isEmpty() || s.toLowerCase().contains(lower));
        });

        requestList.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) -> {
            if (sel != null) showRequestDetail(sel);
        });

        webEngine.getLoadWorker().stateProperty().addListener((obs, old, state) -> {
            switch (state) {
                case RUNNING -> reStatus.setText("Loading...");
                case SUCCEEDED -> {
                    reStatus.setText("Loaded: " + webEngine.getLocation());
                    urlField.setText(webEngine.getLocation());
                    injectRequestInterceptor();
                    loadStorage();
                }
                case FAILED -> reStatus.setText("Failed to load page.");
                default -> {}
            }
        });

        webEngine.setOnAlert(event -> {
            consoleOutput.appendText("[ALERT] " + event.getData() + "\n");
        });

        // Console message handling via JS injection (fallback for JavaFX 21.0.2)
        try {
            webEngine.executeScript(
                "(function(){var _origLog=console.log;var _origWarn=console.warn;var _origErr=console.error;" +
                "console.log=function(){_origLog.apply(console,arguments);window.__wagyuConsoleLog=arguments[0];};" +
                "console.warn=function(){_origWarn.apply(console,arguments);window.__wagyuConsoleWarn=arguments[0];};" +
                "console.error=function(){_origErr.apply(console,arguments);window.__wagyuConsoleErr=arguments[0];};})()"
            );
        } catch (Exception ignored) {}
    }

    @FXML
    private void navigate() {
        String url = urlField.getText();
        if (url == null || url.isBlank()) return;
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        webEngine.load(url);
        reStatus.setText("Navigating to " + url + "...");
    }

    @FXML
    private void reloadPage() {
        webEngine.reload();
    }

    @FXML
    private void openDevTools() {
        try {
            webEngine.executeScript(
                "if(window.__wagyuDevTools) { window.__wagyuDevTools = false; } " +
                "else { window.__wagyuDevTools = true; }"
            );
            reStatus.setText("DevTools toggle sent (console logs enabled).");
        } catch (Exception e) {
            reStatus.setText("DevTools: " + e.getMessage());
        }
    }

    @FXML
    private void beautifyJs() {
        String code = jsEditor.getText();
        if (code == null || code.isBlank()) {
            reStatus.setText("No JavaScript to beautify. Load a page first, then extract JS.");
            return;
        }
        jsEditor.setText(beautify(code));
        reStatus.setText("JavaScript beautified.");
    }

    private String beautify(String minified) {
        StringBuilder sb = new StringBuilder();
        int indent = 0;
        boolean inString = false;
        char stringChar = 0;
        boolean escaped = false;

        for (int i = 0; i < minified.length(); i++) {
            char c = minified.charAt(i);

            if (escaped) {
                sb.append(c);
                escaped = false;
                continue;
            }

            if (inString) {
                sb.append(c);
                if (c == '\\') escaped = true;
                else if (c == stringChar) inString = false;
                continue;
            }

            if (c == '"' || c == '\'' || c == '`') {
                inString = true;
                stringChar = c;
                sb.append(c);
                continue;
            }

            switch (c) {
                case '{':
                    sb.append(c).append("\n");
                    indent++;
                    sb.append("  ".repeat(indent));
                    break;
                case '}':
                    indent = Math.max(0, indent - 1);
                    sb.append("\n").append("  ".repeat(indent)).append(c);
                    break;
                case ';':
                    sb.append(c).append("\n").append("  ".repeat(indent));
                    break;
                case ',':
                    sb.append(c).append("\n").append("  ".repeat(indent));
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString().replaceAll("\\s+\n", "\n").replaceAll("\n{3,}", "\n\n").trim();
    }

    private void injectRequestInterceptor() {
        String js = """
            (function() {
                if(window.__wagyuInterceptor) return;
                window.__wagyuInterceptor = true;
                window.__wagyuRequests = [];

                const origFetch = window.fetch;
                window.fetch = function() {
                    const url = arguments[0] instanceof Request ? arguments[0].url : arguments[0];
                    const method = arguments[1] && arguments[1].method ? arguments[1].method : 'GET';
                    const body = arguments[1] && arguments[1].body ? String(arguments[1].body) : '';
                    window.__wagyuRequests.push({
                        method: method,
                        url: url,
                        body: body,
                        time: new Date().toISOString()
                    });
                    return origFetch.apply(this, arguments).then(function(resp) {
                        resp.clone().text().then(function(t) {
                            window.__wagyuRequests[window.__wagyuRequests.length-1].status = resp.status;
                            window.__wagyuRequests[window.__wagyuRequests.length-1].response = t.substring(0, 5000);
                        });
                        return resp;
                    });
                };

                const origXHR = XMLHttpRequest.prototype.open;
                XMLHttpRequest.prototype.open = function(method, url) {
                    this.__wagyuMethod = method;
                    this.__wagyuUrl = url;
                    this.addEventListener('load', function() {
                        window.__wagyuRequests.push({
                            method: this.__wagyuMethod,
                            url: this.__wagyuUrl,
                            status: this.status,
                            response: this.responseText ? this.responseText.substring(0, 5000) : '',
                            time: new Date().toISOString()
                        });
                    });
                    return origXHR.apply(this, arguments);
                };
            })();
        """;
        try {
            webEngine.executeScript(js);
        } catch (Exception e) {
            reStatus.setText("Interceptor inject failed: " + e.getMessage());
        }
    }

    @FXML
    private void refreshRequests() {
        try {
            Object result = webEngine.executeScript(
                "JSON.stringify(window.__wagyuRequests || [])"
            );
            if (result == null) return;
            String json = result.toString();
            parseCapturedRequests(json);
            updateRequestList();
            reStatus.setText("Refreshed " + allRequests.size() + " captured requests.");
        } catch (Exception e) {
            reStatus.setText("Refresh failed: " + e.getMessage());
        }
    }

    private void parseCapturedRequests(String json) {
        capturedRequests.clear();
        allRequests.clear();
        json = json.trim();
        if (json.startsWith("[")) json = json.substring(1);
        if (json.endsWith("]")) json = json.substring(0, json.length() - 1);
        if (json.isEmpty()) return;

        String[] entries = json.split("\\},\\{");
        for (int i = 0; i < entries.length; i++) {
            String entry = entries[i].replaceAll("[{}]", "").trim();
            String method = extractJsonField(entry, "method");
            String url = extractJsonField(entry, "url");
            String status = extractJsonField(entry, "status");
            String response = extractJsonField(entry, "response");

            if (url != null && !url.isEmpty()) {
                String label = (method != null ? method : "GET") + " " + url + (status != null ? " [" + status + "]" : "");
                allRequests.add(label);
                capturedRequests.add(new ReAnalysisResult(url, method != null ? method : "GET", response));
            }
        }
        endpointCount.setText("Endpoints: " + capturedRequests.size());
    }

    private String extractJsonField(String json, String field) {
        String pattern = "\"" + field + "\":";
        int idx = json.indexOf(pattern);
        if (idx < 0) return null;
        int start = idx + pattern.length();
        if (start >= json.length()) return null;

        if (json.charAt(start) == '"') {
            start++;
            int end = json.indexOf("\"", start);
            if (end < 0) return json.substring(start);
            return json.substring(start, end);
        } else {
            int end = json.indexOf(",", start);
            if (end < 0) end = json.length();
            return json.substring(start, end).trim();
        }
    }

    private void updateRequestList() {
        requestFilter.setText("");
        filteredRequests.setPredicate(s -> true);
    }

    private void showRequestDetail(String label) {
        int idx = allRequests.indexOf(label);
        if (idx < 0 || idx >= capturedRequests.size()) return;
        ReAnalysisResult r = capturedRequests.get(idx);
        StringBuilder sb = new StringBuilder();
        sb.append("Method: ").append(r.getMethod()).append("\n");
        sb.append("URL: ").append(r.getEndpoint()).append("\n");
        sb.append("Time: ").append(r.getTimestamp()).append("\n");
        sb.append("\n--- Response ---\n");
        sb.append(r.getResponseData() != null ? r.getResponseData() : "(no response captured)");
        responseDetail.setText(sb.toString());

        String jsCode = r.getResponseData();
        if (jsCode != null && (jsCode.contains("function") || jsCode.contains("var ") || jsCode.contains("const ") || jsCode.contains("=>"))) {
            jsEditor.setText(beautify(jsCode));
        }
    }

    @FXML
    private void clearRequests() {
        allRequests.clear();
        capturedRequests.clear();
        responseDetail.clear();
        endpointCount.setText("Endpoints: 0");
        try { webEngine.executeScript("window.__wagyuRequests = []"); } catch (Exception ignored) {}
        reStatus.setText("Requests cleared.");
    }

    @FXML
    private void loadStorage() {
        StringBuilder sb = new StringBuilder();
        try {
            Object ls = webEngine.executeScript(
                "(function(){var r={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);r[k]=localStorage.getItem(k);}return JSON.stringify(r);})()"
            );
            sb.append("=== localStorage ===\n").append(ls != null ? formatJson(ls.toString()) : "(empty)").append("\n\n");

            Object ss = webEngine.executeScript(
                "(function(){var r={};for(var i=0;i<sessionStorage.length;i++){var k=sessionStorage.key(i);r[k]=sessionStorage.getItem(k);}return JSON.stringify(r);})()"
            );
            sb.append("=== sessionStorage ===\n").append(ss != null ? formatJson(ss.toString()) : "(empty)").append("\n\n");

            Object cookies = webEngine.executeScript("document.cookie");
            sb.append("=== cookies ===\n").append(cookies != null ? cookies.toString() : "(empty)");
        } catch (Exception e) {
            sb.append("Error loading storage: ").append(e.getMessage());
        }
        storageViewer.setText(sb.toString());
    }

    @FXML
    private void refreshStorage() {
        loadStorage();
        reStatus.setText("Storage refreshed.");
    }

    private String formatJson(String json) {
        return json.replace(",", ",\n").replace("{", "{\n").replace("}", "\n}");
    }

    @FXML
    private void exportAnalysis() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export Analysis");
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setInitialFileName("re_analysis_" + ts + ".txt");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt", "*.json"));
        File file = chooser.showSaveDialog(webView.getScene().getWindow());
        if (file == null) return;

        try {
            StringBuilder sb = new StringBuilder();
            sb.append("Reverse Engineering Analysis Export\n");
            sb.append("URL: ").append(urlField.getText()).append("\n");
            sb.append("Time: ").append(LocalDateTime.now()).append("\n");
            sb.append("Endpoints captured: ").append(capturedRequests.size()).append("\n\n");

            for (ReAnalysisResult r : capturedRequests) {
                sb.append("--- ").append(r.getMethod()).append(" ").append(r.getEndpoint()).append(" ---\n");
                sb.append("Response: ").append(r.getResponseData() != null ? r.getResponseData().substring(0, Math.min(500, r.getResponseData().length())) : "N/A").append("\n\n");
            }

            sb.append("\n=== localStorage ===\n").append(storageViewer.getText());
            sb.append("\n=== Console ===\n").append(consoleOutput.getText());

            Files.writeString(file.toPath(), sb.toString());
            reStatus.setText("Exported to " + file.getName());
        } catch (IOException e) {
            reStatus.setText("Export failed: " + e.getMessage());
        }
    }
}
