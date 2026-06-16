package com.wagyu.ui.controllers;

import com.wagyu.core.decoder.Decoder;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextArea;
import org.springframework.stereotype.Component;

@Component
public class DecoderController {

    @FXML private ComboBox<String> inputType;
    @FXML private TextArea inputText;
    @FXML private TextArea outputText;

    @FXML
    public void initialize() {
        inputType.getItems().addAll(
                "Base64", "Base64 URL", "URL", "HTML Entity", "Hex", "Binary"
        );
        inputType.getSelectionModel().selectFirst();
    }

    @FXML
    private void encode() {
        String input = inputText.getText();
        if (input == null || input.isEmpty()) return;

        Decoder.Encoding encoding = switch (inputType.getSelectionModel().getSelectedIndex()) {
            case 1 -> Decoder.Encoding.BASE64_URL;
            case 2 -> Decoder.Encoding.URL;
            case 3 -> Decoder.Encoding.HTML_ENTITY;
            case 4 -> Decoder.Encoding.HEX;
            case 5 -> Decoder.Encoding.BINARY;
            default -> Decoder.Encoding.BASE64;
        };

        outputText.setText(Decoder.encode(input, encoding));
    }

    @FXML
    private void decode() {
        String input = inputText.getText();
        if (input == null || input.isEmpty()) return;

        Decoder.Encoding encoding = switch (inputType.getSelectionModel().getSelectedIndex()) {
            case 1 -> Decoder.Encoding.BASE64_URL;
            case 2 -> Decoder.Encoding.URL;
            case 3 -> Decoder.Encoding.HTML_ENTITY;
            case 4 -> Decoder.Encoding.HEX;
            default -> Decoder.Encoding.BASE64;
        };

        try {
            outputText.setText(Decoder.decode(input, encoding));
        } catch (Exception e) {
            outputText.setText("Decode error: " + e.getMessage());
        }
    }

    @FXML
    private void hashMd5() {
        String input = inputText.getText();
        if (input != null && !input.isEmpty()) {
            outputText.setText(Decoder.md5Hash(input));
        }
    }

    @FXML
    private void hashSha256() {
        String input = inputText.getText();
        if (input != null && !input.isEmpty()) {
            outputText.setText(Decoder.sha256Hash(input));
        }
    }

    @FXML
    private void clear() {
        inputText.clear();
        outputText.clear();
    }

    // ── Stub FXML handlers ────────────────────────────────────
    @FXML private void hexDump() {
        String input = inputText.getText();
        if (input == null || input.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        byte[] bytes = input.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            sb.append(String.format("%02X ", bytes[i]));
            if ((i + 1) % 16 == 0) sb.append("\n");
        }
        outputText.setText(sb.toString());
    }

    @FXML private void copyOutput() {
        if (outputText != null && !outputText.getText().isEmpty()) {
            javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
            cc.putString(outputText.getText());
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
        }
    }

    @FXML private void sendOutputToInput() {
        if (outputText != null && inputText != null) {
            inputText.setText(outputText.getText());
        }
    }
}
