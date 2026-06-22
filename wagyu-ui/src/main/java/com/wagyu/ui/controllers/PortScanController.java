package com.wagyu.ui.controllers;

import com.wagyu.ui.model.ScanResult;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class PortScanController {

    @FXML private TextField targetField;
    @FXML private ToggleGroup scanTypeGroup;
    @FXML private RadioButton scanSYN, scanTCP, scanUDP, scanACK, scanNULL, scanFIN, scanXMAS;
    @FXML private ToggleGroup portGroup;
    @FXML private RadioButton portDefault, portTop100, portTop1000, portAll, portCustom;
    @FXML private TextField customPorts;
    @FXML private CheckBox skipDiscovery, pingOnly, tcpSynProbe, tcpAckProbe, udpProbe;
    @FXML private TextField tcpSynPorts, tcpAckPorts;
    @FXML private CheckBox versionDetect, osDetect;
    @FXML private Slider versionIntensity;
    @FXML private ComboBox<String> nseCategory;
    @FXML private TextField nseScripts, nseArgs;
    @FXML private ToggleGroup timingGroup;
    @FXML private RadioButton timingT1, timingT2, timingT3, timingT4, timingT5;
    @FXML private TextField minRate, maxRate;
    @FXML private CheckBox fragmentPackets, decoy, sourcePort, spoofIp;
    @FXML private TextField decoyAddrs, sourcePortVal, spoofIpVal;
    @FXML private CheckBox outputNormal, outputXml, outputGrepable;
    @FXML private TextArea commandPreview;
    @FXML private TextArea terminalOutput;
    @FXML private Label scanStatus;
    @FXML private ListView<String> historyList;

    @Autowired private ScopeController scopeController;

    private final ObservableList<String> history = FXCollections.observableArrayList();
    private Process currentProcess;

    @FXML
    public void initialize() {
        // Assign ToggleGroups programmatically
        scanSYN.setToggleGroup(scanTypeGroup);
        scanTCP.setToggleGroup(scanTypeGroup);
        scanUDP.setToggleGroup(scanTypeGroup);
        scanACK.setToggleGroup(scanTypeGroup);
        scanNULL.setToggleGroup(scanTypeGroup);
        scanFIN.setToggleGroup(scanTypeGroup);
        scanXMAS.setToggleGroup(scanTypeGroup);

        portDefault.setToggleGroup(portGroup);
        portTop100.setToggleGroup(portGroup);
        portTop1000.setToggleGroup(portGroup);
        portAll.setToggleGroup(portGroup);
        portCustom.setToggleGroup(portGroup);

        timingT1.setToggleGroup(timingGroup);
        timingT2.setToggleGroup(timingGroup);
        timingT3.setToggleGroup(timingGroup);
        timingT4.setToggleGroup(timingGroup);
        timingT5.setToggleGroup(timingGroup);

        // Defaults
        scanTypeGroup.selectToggle(scanSYN);
        portGroup.selectToggle(portDefault);
        timingGroup.selectToggle(timingT3);

        // NSE categories
        nseCategory.setItems(FXCollections.observableArrayList(
                "", "default", "safe", "vuln", "auth", "broadcast",
                "brute", "discovery", "dos", "exploit", "external",
                "fuzzer", "intrusive", "malware", "version"
        ));
        nseCategory.getSelectionModel().selectFirst();
        historyList.setItems(history);

        // Add listeners so preview updates on any change
        scanTypeGroup.selectedToggleProperty().addListener((obs, o, n) -> updatePreview());
        portGroup.selectedToggleProperty().addListener((obs, o, n) -> updatePreview());
        timingGroup.selectedToggleProperty().addListener((obs, o, n) -> updatePreview());
        versionDetect.selectedProperty().addListener((obs, o, n) -> updatePreview());
        osDetect.selectedProperty().addListener((obs, o, n) -> updatePreview());
        skipDiscovery.selectedProperty().addListener((obs, o, n) -> updatePreview());
        pingOnly.selectedProperty().addListener((obs, o, n) -> updatePreview());
        fragmentPackets.selectedProperty().addListener((obs, o, n) -> updatePreview());
        outputNormal.selectedProperty().addListener((obs, o, n) -> updatePreview());
        outputXml.selectedProperty().addListener((obs, o, n) -> updatePreview());
        outputGrepable.selectedProperty().addListener((obs, o, n) -> updatePreview());
        targetField.textProperty().addListener((obs, o, n) -> updatePreview());
        customPorts.textProperty().addListener((obs, o, n) -> updatePreview());
        nseScripts.textProperty().addListener((obs, o, n) -> updatePreview());
        nseArgs.textProperty().addListener((obs, o, n) -> updatePreview());
        minRate.textProperty().addListener((obs, o, n) -> updatePreview());
        maxRate.textProperty().addListener((obs, o, n) -> updatePreview());
        tcpSynPorts.textProperty().addListener((obs, o, n) -> updatePreview());
        tcpAckPorts.textProperty().addListener((obs, o, n) -> updatePreview());
        decoyAddrs.textProperty().addListener((obs, o, n) -> updatePreview());
        sourcePortVal.textProperty().addListener((obs, o, n) -> updatePreview());
        spoofIpVal.textProperty().addListener((obs, o, n) -> updatePreview());
        nseCategory.valueProperty().addListener((obs, o, n) -> updatePreview());
        versionIntensity.valueProperty().addListener((obs, o, n) -> updatePreview());

        updatePreview();
    }

    @FXML
    private void updatePreview() {
        String cmd = buildCommand();
        commandPreview.setText(cmd);
    }

    private String buildCommand() {
        StringBuilder sb = new StringBuilder("nmap");

        // Scan type
        if (scanSYN.isSelected()) sb.append(" -sS");
        else if (scanTCP.isSelected()) sb.append(" -sT");
        else if (scanUDP.isSelected()) sb.append(" -sU");
        else if (scanACK.isSelected()) sb.append(" -sA");
        else if (scanNULL.isSelected()) sb.append(" -sN");
        else if (scanFIN.isSelected()) sb.append(" -sF");
        else if (scanXMAS.isSelected()) sb.append(" -sX");

        // Ports
        if (portTop100.isSelected()) sb.append(" --top-ports 100");
        else if (portTop1000.isSelected()) sb.append(" --top-ports 1000");
        else if (portAll.isSelected()) sb.append(" -p-");
        else if (portCustom.isSelected() && customPorts.getText() != null && !customPorts.getText().isBlank()) {
            sb.append(" -p ").append(customPorts.getText().trim());
        }

        // Host discovery
        if (skipDiscovery.isSelected()) sb.append(" -Pn");
        if (pingOnly.isSelected()) sb.append(" -sn");
        if (tcpSynProbe.isSelected()) {
            sb.append(" -PS");
            if (tcpSynPorts.getText() != null && !tcpSynPorts.getText().isBlank()) sb.append(" ").append(tcpSynPorts.getText().trim());
        }
        if (tcpAckProbe.isSelected()) {
            sb.append(" -PA");
            if (tcpAckPorts.getText() != null && !tcpAckPorts.getText().isBlank()) sb.append(" ").append(tcpAckPorts.getText().trim());
        }
        if (udpProbe.isSelected()) sb.append(" -PU");

        // Service/Version
        if (versionDetect.isSelected()) {
            sb.append(" -sV --version-intensity ").append((int) versionIntensity.getValue());
        }
        if (osDetect.isSelected()) sb.append(" -O");

        // NSE Scripts
        String cat = nseCategory.getValue();
        if (cat != null && !cat.isEmpty()) {
            sb.append(" --script ").append(cat);
            if (nseScripts.getText() != null && !nseScripts.getText().isBlank()) {
                sb.append(",").append(nseScripts.getText().trim());
            }
        } else if (nseScripts.getText() != null && !nseScripts.getText().isBlank()) {
            sb.append(" --script ").append(nseScripts.getText().trim());
        }
        if (nseArgs.getText() != null && !nseArgs.getText().isBlank()) {
            sb.append(" --script-args ").append(nseArgs.getText().trim());
        }

        // Timing
        if (timingT1.isSelected()) sb.append(" -T1");
        else if (timingT2.isSelected()) sb.append(" -T2");
        else if (timingT4.isSelected()) sb.append(" -T4");
        else if (timingT5.isSelected()) sb.append(" -T5");

        if (minRate.getText() != null && !minRate.getText().isBlank()) sb.append(" --min-rate ").append(minRate.getText().trim());
        if (maxRate.getText() != null && !maxRate.getText().isBlank()) sb.append(" --max-rate ").append(maxRate.getText().trim());

        // Evasion
        if (fragmentPackets.isSelected()) sb.append(" -f");
        if (decoy.isSelected() && decoyAddrs.getText() != null && !decoyAddrs.getText().isBlank()) {
            sb.append(" -D ").append(decoyAddrs.getText().trim());
        }
        if (sourcePort.isSelected() && sourcePortVal.getText() != null && !sourcePortVal.getText().isBlank()) {
            sb.append(" --source-port ").append(sourcePortVal.getText().trim());
        }
        if (spoofIp.isSelected() && spoofIpVal.getText() != null && !spoofIpVal.getText().isBlank()) {
            sb.append(" -S ").append(spoofIpVal.getText().trim());
        }

        // Output
        if (outputXml.isSelected()) sb.append(" -oX -");
        else if (outputGrepable.isSelected()) sb.append(" -oG -");
        else if (outputNormal.isSelected()) sb.append(" -oN -");

        // Target
        String target = targetField.getText();
        if (target != null && !target.isBlank()) sb.append(" ").append(target.trim());

        return sb.toString();
    }

    @FXML
    private void runScan() {
        String target = targetField.getText();
        if (target == null || target.isBlank()) {
            scanStatus.setText("No target specified.");
            return;
        }

        if (!scopeController.isTargetInScope(target)) {
            if (MainController.isScopeEnabled()) {
                Alert alert = new Alert(Alert.AlertType.WARNING,
                        "WARNING: Target '" + target + "' is OUT OF SCOPE.\n\n"
                        + "Only test assets that are marked as in-scope in the Scope tab.\n"
                        + "Unauthorized testing is illegal.\n\n"
                        + "Disable scope enforcement in the top bar to override.",
                        ButtonType.OK);
                alert.setTitle("Scope Violation");
                alert.setHeaderText(null);
                alert.showAndWait();
                return;
            } else {
                scanStatus.setText("Scope disabled — proceeding with out-of-scope target.");
            }
        }

        String cmd = buildCommand();
        commandPreview.setText(cmd);

        terminalOutput.clear();
        scanStatus.setText("Running...");
        currentProcess = null;

        final String finalCmd = cmd;

        new Thread(() -> {
            try {
                String[] cmdParts = finalCmd.split("\\s+");
                ProcessBuilder pb = new ProcessBuilder(cmdParts);
                pb.redirectErrorStream(true);
                currentProcess = pb.start();

                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(currentProcess.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                        final String currentLine = line;
                        Platform.runLater(() -> {
                            terminalOutput.appendText(currentLine + "\n");
                            terminalOutput.setScrollTop(Double.MAX_VALUE);
                        });
                    }
                }

                int exitCode = currentProcess.waitFor();
                String finalOutput = output.toString();
                Platform.runLater(() -> {
                    scanStatus.setText(exitCode == 0 ? "Completed" : "Failed (exit " + exitCode + ")");
                    history.add(0, "[" + timestamp() + "] " + target + " — " + exitCode);
                    saveOutput(target, finalOutput);
                });
            } catch (IOException e) {
                Platform.runLater(() -> scanStatus.setText("nmap not found. Install: apt install nmap"));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Platform.runLater(() -> scanStatus.setText("Stopped."));
            }
        }, "nmap-thread").start();
    }

    @FXML
    private void stopScan() {
        if (currentProcess != null && currentProcess.isAlive()) {
            currentProcess.destroyForcibly();
            scanStatus.setText("Stopped.");
        }
    }

    @FXML
    private void copyCommand() {
        ClipboardContent cc = new ClipboardContent();
        cc.putString(commandPreview.getText());
        Clipboard.getSystemClipboard().setContent(cc);
    }

    @FXML
    private void copyOutput() {
        ClipboardContent cc = new ClipboardContent();
        cc.putString(terminalOutput.getText());
        Clipboard.getSystemClipboard().setContent(cc);
    }

    @FXML
    private void clearHistory() {
        history.clear();
    }

    @FXML
    private void loadFromScope() {
        List<String> targets = scopeController.getInScopeTargets();
        if (targets.isEmpty()) {
            scanStatus.setText("No in-scope targets in Scope tab.");
            return;
        }
        targetField.setText(String.join(",", targets));
        scanStatus.setText("Loaded " + targets.size() + " target(s) from Scope.");
    }

    private void saveOutput(String target, String output) {
        try {
            Path dir = Paths.get(System.getProperty("user.home"), "Desktop", "outputs");
            Files.createDirectories(dir);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String safeTarget = target.replaceAll("[^a-zA-Z0-9\\.\\-]", "_");
            Path file = dir.resolve("nmap_" + safeTarget + "_" + ts + ".txt");
            Files.writeString(file, output);
        } catch (IOException e) {
            scanStatus.setText("Failed to save output: " + e.getMessage());
        }
    }

    private String timestamp() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }
}
