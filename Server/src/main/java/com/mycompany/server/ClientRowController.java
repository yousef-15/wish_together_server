package com.mycompany.server;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;

public class ClientRowController {

    @FXML
    private GridPane root;
    @FXML
    private Label idLabel, nameLabel, ipLabel, timeLabel, statusLabel;
    @FXML
    private Button disconnectBtn;

    public void setData(String id, String username, String ip, String time, boolean active) {
        idLabel.setText(id);
        nameLabel.setText(username);
        ipLabel.setText(ip);
        timeLabel.setText(time);
        statusLabel.setText(active ? "● Active" : "● Idle");
        statusLabel.getStyleClass().removeAll("row-badge-active", "row-badge-idle");
        statusLabel.getStyleClass().add(active ? "row-badge-active" : "row-badge-idle");
        root.setUserData(
                id + " " + username + " " + ip
        );
    }

    @FXML
    private void onDisconnect() {
        MainLayoutController.get().askDisconnect(
                nameLabel.getText() + " (" + idLabel.getText() + ")",
                () -> {

                    if (root.getParent() instanceof Pane) {
                        Pane parent = (Pane) root.getParent();
                        parent.getChildren().remove(root);
                    }
                });
    }
}
