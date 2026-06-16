package com.wagyu.ui.controllers;

import com.wagyu.core.comparer.Comparer;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import org.springframework.stereotype.Component;

@Component
public class ComparerController {

    @FXML private TextArea item1;
    @FXML private TextArea item2;
    @FXML private Label    diffStats;
    @FXML private TextArea diffOutput;

    @FXML
    private void compare() {
        String left = item1.getText();
        String right = item2.getText();
        if (left == null || right == null) return;

        Comparer.DiffResult result = Comparer.diff(left, right);
        diffOutput.setText(result.toUnifiedDiff());
        diffStats.setText(String.format("Equal: %d | Added: %d | Removed: %d",
                result.equalCount(), result.addedCount(), result.removedCount()));
    }

    @FXML
    private void clear() {
        item1.clear();
        item2.clear();
        if (diffOutput != null) diffOutput.clear();
        if (diffStats  != null) diffStats.setText("");
    }

    // ── Stub FXML handlers ────────────────────────────────────
    @FXML private void pasteItem1() {
        String clip = Clipboard.getSystemClipboard().getString();
        if (clip != null && item1 != null) item1.setText(clip);
    }

    @FXML private void pasteItem2() {
        String clip = Clipboard.getSystemClipboard().getString();
        if (clip != null && item2 != null) item2.setText(clip);
    }

    @FXML private void loadItem1()   { /* TODO: FileChooser */ }
    @FXML private void loadItem2()   { /* TODO: FileChooser */ }

    @FXML private void clearItem1()  { if (item1 != null) item1.clear(); }
    @FXML private void clearItem2()  { if (item2 != null) item2.clear(); }

    @FXML private void copyDiff() {
        if (diffOutput != null && !diffOutput.getText().isEmpty()) {
            ClipboardContent cc = new ClipboardContent();
            cc.putString(diffOutput.getText());
            Clipboard.getSystemClipboard().setContent(cc);
        }
    }
}
