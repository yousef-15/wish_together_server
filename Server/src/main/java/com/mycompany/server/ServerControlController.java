package com.mycompany.server;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

/** صفحة Server Control: Start / Stop والحالة */
public class ServerControlController {

    @FXML private Label stateBadge, stateText, ipLabel, portLabel;
    @FXML private Button startBtn, stopBtn;

    @FXML
    public void initialize() {
        apply(MainLayoutController.running.get());
        // أي تغيير في حالة السيرفر (من أي مكان) يتعكس هنا لوحده
        MainLayoutController.running.addListener((o, was, on) -> apply(on));
    }

    /** زرار Start Server */
    @FXML
    private void onStart() {
        MainLayoutController.running.set(true);
        // TODO: شغّلي السيرفر الحقيقي هنا
    }

    /** زرار Stop Server: بيفتح dialog التأكيد الأول */
    @FXML
    private void onStop() {
        MainLayoutController.get().askStop(() -> {
            MainLayoutController.running.set(false);
            // TODO: وقفي السيرفر الحقيقي هنا
        });
    }

     
    public void setAddress(String ip, int port) {
        ipLabel.setText(ip);
        portLabel.setText(String.valueOf(port));
    }

     
    private void apply(boolean on) {
        stateBadge.setText(on ? "● Running" : "● Stopped");
        stateBadge.getStyleClass().removeAll("badge-running", "badge-stopped");
        stateBadge.getStyleClass().add(on ? "badge-running" : "badge-stopped");
        stateText.setText(on ? "Accepting client connections" : "Not accepting connections");
        startBtn.setDisable(on);
        stopBtn.setDisable(!on);
    }
}
