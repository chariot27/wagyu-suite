package com.wagyu.ui.controllers;

import com.wagyu.ui.model.ScopeEntry;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import java.util.stream.Collectors;

@Component
public class ScopeController {

    @FXML private TextArea scopeInput;
    @FXML private TableView<ScopeEntry> scopeTable;
    @FXML private TableColumn<ScopeEntry, Boolean> colTestable;
    @FXML private TableColumn<ScopeEntry, String> colAsset;
    @FXML private TableColumn<ScopeEntry, String> colType;
    @FXML private TableColumn<ScopeEntry, String> colStatus;
    @FXML private TableColumn<ScopeEntry, String> colNotes;
    @FXML private Label totalAssets;
    @FXML private Label inScopeCount;
    @FXML private Label outOfScopeCount;
    @FXML private Label testableCount;
    @FXML private CheckBox selectAllCheckbox;
    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;
    @FXML private Label toolStatusLabel;

    private final ObservableList<ScopeEntry> scopeEntries = FXCollections.observableArrayList();
    private Process currentProcess;

    @FXML
    public void initialize() {
        colTestable.setCellValueFactory(new PropertyValueFactory<>("testable"));
        colTestable.setCellFactory(CheckBoxTableCell.forTableColumn(colTestable));
        colTestable.setEditable(true);

        colAsset.setCellValueFactory(new PropertyValueFactory<>("asset"));
        colType.setCellValueFactory(new PropertyValueFactory<>("type"));
        colStatus.setCellValueFactory(cellData -> {
            StringProperty prop = new SimpleStringProperty(cellData.getValue().getStatus());
            prop.addListener((obs, old, val) -> cellData.getValue().setStatus(val));
            return prop;
        });
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setStyle(""); return; }
                setText(item);
                setStyle(switch (item) {
                    case "in-scope" -> "-fx-text-fill:#28a745; -fx-font-weight:bold;";
                    case "out-of-scope" -> "-fx-text-fill:#dc3545; -fx-font-weight:bold;";
                    case "wildcard" -> "-fx-text-fill:#fd7e14; -fx-font-weight:bold;";
                    default -> "-fx-text-fill:#6c757d;";
                });
            }
        });

        colNotes.setCellValueFactory(new PropertyValueFactory<>("notes"));

        scopeTable.setItems(scopeEntries);
        scopeTable.setEditable(true);
        colTestable.setEditable(true);

        updateCounts();
    }

    @FXML
    private void parseScope() {
        String raw = scopeInput.getText();
        if (raw == null || raw.isBlank()) {
            statusLabel.setText("No scope text to parse.");
            return;
        }

        scopeEntries.clear();
        String[] lines = raw.split("\\R");
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue;

            for (String asset : parseLine(line)) {
                String type = classifyAsset(asset);
                String status = "in-scope";
                if (asset.startsWith("-") || asset.startsWith("!") || line.toLowerCase().contains("out of scope") || line.toLowerCase().contains("excluded")) {
                    asset = asset.replaceFirst("^[-!]", "").trim();
                    status = "out-of-scope";
                }
                if (type.equals("wildcard")) status = "wildcard";

                scopeEntries.add(new ScopeEntry(asset, type, status, ""));
            }
        }
        updateCounts();
        statusLabel.setText("Parsed " + scopeEntries.size() + " assets from scope.");
    }

    private List<String> parseLine(String line) {
        List<String> results = new ArrayList<>();

        // HackerOne format: *.example.com *.example.org
        // Bugcrowd format: *.example.com
        // Generic: one asset per line
        String[] parts = line.split("[\\s,;|]+");
        for (String part : parts) {
            part = part.trim();
            if (!part.isEmpty() && !part.startsWith("#") && !part.startsWith("//")) {
                results.add(part);
            }
        }
        return results;
    }

    private String classifyAsset(String asset) {
        if (asset.isEmpty()) return "unknown";

        // CIDR
        if (asset.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}/\\d{1,2}")) return "cidr";

        // IP address
        if (asset.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}")) return "ip";

        // Wildcard domain
        if (asset.startsWith("*.")) return "wildcard";

        // URL
        if (asset.startsWith("http://") || asset.startsWith("https://")) return "url";

        // Mobile app
        if (asset.matches(".*\\.(apk|ipa)$") || asset.contains("://") && (asset.contains("play.google") || asset.contains("apps.apple"))) return "mobile";

        // Domain
        if (asset.matches("[a-zA-Z0-9\\-\\.]+\\.[a-zA-Z]{2,}")) return "domain";

        return "other";
    }

    @FXML
    private void clearScope() {
        scopeEntries.clear();
        scopeInput.clear();
        updateCounts();
        statusLabel.setText("Scope cleared.");
    }

    @FXML
    private void toggleAllTestable() {
        boolean selected = selectAllCheckbox.isSelected();
        for (ScopeEntry entry : scopeEntries) {
            entry.setTestable(selected);
        }
        scopeTable.refresh();
        updateCounts();
    }

    @FXML
    private void runSubfinder() {
        List<String> inScopeDomains = scopeEntries.stream()
                .filter(e -> e.isTestable() && !"out-of-scope".equals(e.getStatus()))
                .filter(e -> e.getType().equals("domain") || e.getType().equals("wildcard") || e.getType().equals("url"))
                .map(ScopeEntry::getAsset)
                .map(a -> {
                    if (a.startsWith("*.")) return a.substring(2);
                    if (a.startsWith("http://") || a.startsWith("https://")) {
                        try {
                            return new java.net.URI(a).getHost();
                        } catch (Exception ex) {
                            return null;
                        }
                    }
                    return a;
                })
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        if (inScopeDomains.isEmpty()) {
            statusLabel.setText("No in-scope domains selected for subfinder.");
            return;
        }

        toolStatusLabel.setText("Running subfinder...");
        progressBar.setVisible(true);
        progressBar.setProgress(-1);

        new Thread(() -> {
            try {
                String targets = String.join(",", inScopeDomains);
                ProcessBuilder pb = new ProcessBuilder("subfinder", "-d", targets, "-silent");
                pb.redirectErrorStream(true);
                currentProcess = pb.start();

                List<String> subdomains = new ArrayList<>();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        line = line.trim();
                        if (!line.isEmpty()) {
                            subdomains.add(line);
                            Platform.runLater(() -> toolStatusLabel.setText("Found: " + subdomains.size() + " subdomains"));
                        }
                    }
                }

                int exitCode = currentProcess.waitFor();
                Platform.runLater(() -> {
                    if (exitCode == 0) {
                        for (String sub : subdomains) {
                            if (scopeEntries.stream().noneMatch(e -> e.getAsset().equals(sub))) {
                                scopeEntries.add(new ScopeEntry(sub, "domain", "in-scope", "auto-discovered"));
                            }
                        }
                        updateCounts();
                        statusLabel.setText("Subfinder completed. Found " + subdomains.size() + " subdomains.");
                    } else {
                        statusLabel.setText("Subfinder failed (exit code " + exitCode + "). Is it installed?");
                    }
                    progressBar.setVisible(false);
                    toolStatusLabel.setText("");
                });
            } catch (IOException e) {
                Platform.runLater(() -> {
                    statusLabel.setText("subfinder not found. Install: go install -v github.com/projectdiscovery/subfinder/v2/cmd/subfinder@latest");
                    progressBar.setVisible(false);
                    toolStatusLabel.setText("");
                });
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "subfinder-thread").start();
    }

    @FXML
    private void exportScope() {
        exportEntries(scopeEntries, "full_scope");
    }

    @FXML
    private void exportInScope() {
        ObservableList<ScopeEntry> inScope = scopeEntries.stream()
                .filter(e -> !"out-of-scope".equals(e.getStatus()))
                .collect(Collectors.toCollection(FXCollections::observableArrayList));
        exportEntries(inScope, "in_scope");
    }

    @FXML
    private void exportOutOfScope() {
        ObservableList<ScopeEntry> outOfScope = scopeEntries.stream()
                .filter(e -> "out-of-scope".equals(e.getStatus()))
                .collect(Collectors.toCollection(FXCollections::observableArrayList));
        exportEntries(outOfScope, "out_of_scope");
    }

    @FXML
    private void importScope() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Scope");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Text Files", "*.txt", "*.csv"),
                new FileChooser.ExtensionFilter("All Files", "*.*")
        );
        File file = chooser.showOpenDialog(scopeInput.getScene().getWindow());
        if (file != null) {
            try {
                String content = Files.readString(file.toPath());
                scopeInput.setText(content);
                statusLabel.setText("Imported: " + file.getName());
            } catch (IOException e) {
                statusLabel.setText("Failed to import: " + e.getMessage());
            }
        }
    }

    private void exportEntries(ObservableList<ScopeEntry> entries, String suffix) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + suffix);
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        chooser.setInitialFileName("scope_" + suffix + "_" + timestamp + ".txt");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Text Files", "*.txt"),
                new FileChooser.ExtensionFilter("CSV Files", "*.csv"),
                new FileChooser.ExtensionFilter("JSON Files", "*.json")
        );
        File file = chooser.showSaveDialog(scopeTable.getScene().getWindow());
        if (file == null) return;

        try {
            String name = file.getName().toLowerCase();
            if (name.endsWith(".csv")) {
                exportCsv(file, entries);
            } else if (name.endsWith(".json")) {
                exportJson(file, entries);
            } else {
                exportTxt(file, entries);
            }
            statusLabel.setText("Exported " + entries.size() + " entries to " + file.getName());
        } catch (IOException e) {
            statusLabel.setText("Export failed: " + e.getMessage());
        }
    }

    private void exportTxt(File file, ObservableList<ScopeEntry> entries) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("# Scope Export - " + LocalDateTime.now());
            pw.println("# Total: " + entries.size());
            pw.println();
            for (ScopeEntry e : entries) {
                pw.printf("%-50s %-15s %-15s %s%n", e.getAsset(), e.getType(), e.getStatus(), e.getNotes());
            }
        }
    }

    private void exportCsv(File file, ObservableList<ScopeEntry> entries) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            pw.println("Asset,Type,Status,Testable,Notes");
            for (ScopeEntry e : entries) {
                pw.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"%n",
                        e.getAsset(), e.getType(), e.getStatus(), e.isTestable(), e.getNotes());
            }
        }
    }

    private void exportJson(File file, ObservableList<ScopeEntry> entries) throws IOException {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < entries.size(); i++) {
            ScopeEntry e = entries.get(i);
            sb.append("  {\"asset\":\"").append(esc(e.getAsset()))
              .append("\",\"type\":\"").append(esc(e.getType()))
              .append("\",\"status\":\"").append(esc(e.getStatus()))
              .append("\",\"testable\":").append(e.isTestable())
              .append(",\"notes\":\"").append(esc(e.getNotes())).append("\"}");
            if (i < entries.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]");
        Files.writeString(file.toPath(), sb.toString());
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private void updateCounts() {
        int total = scopeEntries.size();
        int inScope = (int) scopeEntries.stream().filter(e -> "in-scope".equals(e.getStatus()) || "wildcard".equals(e.getStatus())).count();
        int outOfScope = (int) scopeEntries.stream().filter(e -> "out-of-scope".equals(e.getStatus())).count();
        int testable = (int) scopeEntries.stream().filter(ScopeEntry::isTestable).count();

        totalAssets.setText(String.valueOf(total));
        inScopeCount.setText(String.valueOf(inScope));
        outOfScopeCount.setText(String.valueOf(outOfScope));
        testableCount.setText(String.valueOf(testable));
    }

    public List<String> getInScopeTargets() {
        return scopeEntries.stream()
                .filter(ScopeEntry::isTestable)
                .filter(e -> !"out-of-scope".equals(e.getStatus()))
                .map(ScopeEntry::getAsset)
                .collect(Collectors.toList());
    }

    public boolean isTargetInScope(String target) {
        if (scopeEntries.isEmpty()) return true;
        for (ScopeEntry entry : scopeEntries) {
            if (!entry.isTestable()) continue;
            if (entry.getAsset().equals(target)) return true;
            if (entry.getType().equals("wildcard") && target.endsWith(entry.getAsset().substring(1))) return true;
            if (entry.getType().equals("cidr") && isIpInCidr(target, entry.getAsset())) return true;
        }
        return false;
    }

    private boolean isIpInCidr(String ip, String cidr) {
        try {
            String[] parts = cidr.split("/");
            long ipNum = ipToLong(ip);
            long cidrNum = ipToLong(parts[0]);
            int prefix = Integer.parseInt(parts[1]);
            long mask = -1L << (32 - prefix);
            return (ipNum & mask) == (cidrNum & mask);
        } catch (Exception e) {
            return false;
        }
    }

    private long ipToLong(String ip) {
        String[] parts = ip.split("\\.");
        return ((long) Integer.parseInt(parts[0]) << 24) +
               ((long) Integer.parseInt(parts[1]) << 16) +
               ((long) Integer.parseInt(parts[2]) << 8) +
               Integer.parseInt(parts[3]);
    }
}
