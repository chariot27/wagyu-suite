package com.wagyu.ui.controllers;

import com.wagyu.core.proxy.UpstreamProxyManager;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class UpstreamProxyController {

    @FXML private CheckBox chkEnableProxy;
    @FXML private TextField txtProxyHost;
    @FXML private TextField txtProxyPort;
    @FXML private Label lblStatus;

    @Autowired
    private UpstreamProxyManager upstreamProxyManager;

    @FXML
    public void initialize() {
        chkEnableProxy.setSelected(upstreamProxyManager.isEnabled());
        txtProxyHost.setText(upstreamProxyManager.getHost());
        txtProxyPort.setText(String.valueOf(upstreamProxyManager.getPort()));

        chkEnableProxy.selectedProperty().addListener((obs, oldV, newV) -> {
            txtProxyHost.setDisable(!newV);
            txtProxyPort.setDisable(!newV);
        });

        txtProxyHost.setDisable(!upstreamProxyManager.isEnabled());
        txtProxyPort.setDisable(!upstreamProxyManager.isEnabled());
    }

    @FXML
    private void saveSettings() {
        upstreamProxyManager.setEnabled(chkEnableProxy.isSelected());
        upstreamProxyManager.setHost(txtProxyHost.getText().trim());
        
        try {
            int port = Integer.parseInt(txtProxyPort.getText().trim());
            upstreamProxyManager.setPort(port);
            lblStatus.setText("Settings saved successfully.");
            lblStatus.setStyle("-fx-text-fill: #3ddc84;");
        } catch (NumberFormatException e) {
            lblStatus.setText("Error: Port must be a valid number.");
            lblStatus.setStyle("-fx-text-fill: #e74c3c;");
            return;
        }
        
        // Clear message after 3 seconds
        new Thread(() -> {
            try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
            javafx.application.Platform.runLater(() -> {
                if (lblStatus.getText().startsWith("Settings")) {
                    lblStatus.setText("");
                }
            });
        }).start();
    }
}
