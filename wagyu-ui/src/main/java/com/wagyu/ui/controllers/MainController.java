package com.wagyu.ui.controllers;

import com.wagyu.proxy.handler.ProxyServer;
import com.wagyu.proxy.intercept.InterceptManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class MainController {

    /* ── FXML bindings ──────────────────────────────────── */
    @FXML private TextField  proxyPort;
    @FXML private CheckBox   interceptToggle;
    @FXML private TextField  targetUrl;
    @FXML private Label      statusPill;
    @FXML private Label      reqCount;
    @FXML private Label      intCount;
    @FXML private Label      statusMsg;
    @FXML private TabPane    mainTabPane;

    /* ── Spring beans ───────────────────────────────────── */
    @Autowired private ProxyServer      proxyServer;
    @Autowired private InterceptManager interceptManager;

    private int totalRequests    = 0;
    private int totalIntercepted = 0;
    private boolean running      = false;

    /* ── Init ───────────────────────────────────────────── */
    @FXML
    public void initialize() {
        interceptManager.setInterceptEnabled(false);

        /* Count every transaction coming from the proxy */
        proxyServer.addTransactionListener(t -> Platform.runLater(() -> {
            totalRequests++;
            reqCount.setText(String.valueOf(totalRequests));
        }));

        /* Count intercepted ones */
        interceptManager.setInterceptCallback((t, d) -> Platform.runLater(() -> {
            if (d == InterceptManager.Decision.INTERCEPT) {
                totalIntercepted++;
                intCount.setText(String.valueOf(totalIntercepted));
            }
        }));

        Platform.runLater(this::startProxy);
    }

    /* ── Proxy controls ─────────────────────────────────── */
    @FXML
    private void startProxy() {
        if (running) return;
        int port;
        try {
            port = Integer.parseInt(proxyPort.getText().trim());
        } catch (NumberFormatException e) {
            alert("Porta inválida", "Digite um número de porta válido (ex: 8080).");
            return;
        }

        new Thread(() -> {
            try {
                proxyServer.start(port);
                running = true;
                Platform.runLater(() -> {
                    statusPill.setText("● RUNNING :" + port);
                    statusPill.getStyleClass().setAll("pill-running");
                    setStatus("Proxy escutando na porta " + port +
                              " — configure seu browser para usar 127.0.0.1:" + port, true);
                });
            } catch (Exception ex) {
                Platform.runLater(() ->
                    setStatus("Erro ao iniciar: " + ex.getMessage(), false));
            }
        }, "proxy-start-thread").start();
    }

    @FXML
    private void stopProxy() {
        proxyServer.stop();
        running = false;
        statusPill.setText("● STOPPED");
        statusPill.getStyleClass().setAll("pill-stopped");
        setStatus("Proxy parado.", false);
    }

    @FXML
    private void toggleIntercept() {
        boolean on = interceptToggle.isSelected();
        interceptManager.setInterceptEnabled(on);
        if (on) {
            setStatus("Intercept ATIVADO — próxima requisição será retida", true);
        } else {
            setStatus("Intercept DESATIVADO — requisições fluem livremente", false);
        }
    }

    @FXML
    private ToggleButton themeToggle;

    @FXML
    private void toggleTheme() {
        boolean dark = themeToggle.isSelected();
        javafx.scene.Scene scene = mainTabPane.getScene();
        if (scene != null) {
            scene.getStylesheets().clear();
            if (dark) {
                scene.getStylesheets().add(getClass().getResource("/css/dracula.css").toExternalForm());
                themeToggle.setText("Light Mode");
            } else {
                scene.getStylesheets().add(getClass().getResource("/css/light.css").toExternalForm());
                themeToggle.setText("Dark Mode");
            }
        }
    }

    @FXML
    private void setTarget() {
        String url = targetUrl.getText().trim();
        if (!url.isEmpty())
            setStatus("Alvo definido: " + url, true);
    }

    public void switchToRepeaterTab() {
        Platform.runLater(() -> {
            if (mainTabPane.getTabs().size() > 1) {
                mainTabPane.getSelectionModel().select(1);
            }
        });
    }



    /* ── Helper ──────────────────────────────────────────── */
    private void setStatus(String msg, boolean ok) {
        Platform.runLater(() -> {
            statusMsg.setText(msg);
            statusMsg.setStyle(ok
                ? "-fx-text-fill:#3ddc84; -fx-font-size:11px;"
                : "-fx-text-fill:#3a4560; -fx-font-size:11px;");
        });
    }

    private void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
