package com.mycompany.server;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class ServerControlController {

    @FXML private Label stateBadge, stateText, ipLabel, portLabel;
    @FXML private Button startBtn, stopBtn;

    @FXML
    public void initialize() {
        MainLayoutController main = MainLayoutController.get();

        setAddress(main.getServerIP(), main.getServerPort());

        apply(MainLayoutController.running.get());

        MainLayoutController.running.addListener(
            (o, was, on) -> apply(on)
        );
    }

    @FXML
    private void onStart() {
        MainLayoutController.get().startServer();
    }

    @FXML
    private void onStop() {
        MainLayoutController.get().askStop(() -> {
            MainLayoutController.get().stopServer();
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
