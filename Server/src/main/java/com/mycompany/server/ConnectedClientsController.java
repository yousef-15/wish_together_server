package com.mycompany.server;

import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

 
public class ConnectedClientsController {

    @FXML private Label totalCount, activeCount, emptyHint, footerCount;
    @FXML private TextField searchField;
    @FXML private Button refreshBtn;
    @FXML private VBox rowsBox, emptyState;

    @FXML
    public void initialize() {
        // أي صف يتضاف أو يتشال: حدّث العدادات
        rowsBox.getChildren().addListener((ListChangeListener<Node>) c -> updateStats());
        MainLayoutController.running.addListener((o, was, on) -> updateStats());
        updateStats();
    }

    /** زرار Refresh */
    @FXML
    private void onRefresh() {
        updateStats();
        // TODO: اطلبي القائمة من السيرفر
    }

    private void updateStats() {
        int total = rowsBox.getChildren().size();
        long active = rowsBox.getChildren().stream()
                .filter(n -> n.lookup(".row-badge-active") != null)
                .count();

        totalCount.setText(String.valueOf(total));
        activeCount.setText(String.valueOf(active));
        footerCount.setText(total + " of " + total + " clients");
        emptyState.setVisible(total == 0);
        emptyHint.setText(MainLayoutController.running.get()
                ? "Clients will appear here as soon as they connect."
                : "Start the server to accept client connections.");

        MainLayoutController.clients.set(total);    // يحدّث الـ status bar و dialog الـ Stop
    }
}
