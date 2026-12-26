package com.mycompany.server;

import ServerClasses.ClientHandler;
import ServerClasses.OnlineUsers;
import java.io.IOException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public class ConnectedClientsController {

    @FXML
    private Label totalCount, activeCount, emptyHint, footerCount;
    @FXML
    private TextField searchField;
    @FXML
    private Button refreshBtn;
    @FXML
    private VBox rowsBox, emptyState;
    private final Map<Integer, Node> clientRows = new HashMap<>();

    private final DateTimeFormatter timeFormatter
            = DateTimeFormatter.ofPattern("MMM dd  HH:mm:ss");

    private Timeline refreshTimer;

    @FXML
    public void initialize() {

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> applySearch()
        );

        updateClients();

        refreshTimer = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> updateClients())
        );

        refreshTimer.setCycleCount(Timeline.INDEFINITE);
        refreshTimer.play();
    }

    @FXML
    private void onRefresh() {
        updateClients();

    }

    private void updateStats() {

        int total = clientRows.size();

        // All connected clients are currently considered active.
        int active = total;

        totalCount.setText(String.valueOf(total));
        activeCount.setText(String.valueOf(active));

        emptyState.setVisible(total == 0);
        emptyState.setManaged(total == 0);

        emptyHint.setText(
                MainLayoutController.running.get()
                ? "Clients will appear here as soon as they connect."
                : "Start the server to accept client connections."
        );

        MainLayoutController.clients.set(total);
    }

    private void updateClients() {

        Map<Integer, ClientHandler> onlineUsers
                = OnlineUsers.getOnlineUsers();

        // Remove disconnected clients
        clientRows.entrySet().removeIf(entry -> {

            if (!onlineUsers.containsKey(entry.getKey())) {
                rowsBox.getChildren().remove(entry.getValue());
                return true;
            }

            return false;
        });

        // Add newly connected clients
        for (Map.Entry<Integer, ClientHandler> entry : onlineUsers.entrySet()) {

            int userId = entry.getKey();
            ClientHandler handler = entry.getValue();

            if (!clientRows.containsKey(userId)) {

                try {

                    FXMLLoader loader = App.loader("ClientRow");
                    Node row = loader.load();

                    ClientRowController controller = loader.getController();

                    String clientId = "CL-" + userId;

                    controller.setData(
                            clientId,
                            handler.getUsername(),
                            handler.getClientIP(),
                            "",
                            true
                    );

                    clientRows.put(userId, row);
                    rowsBox.getChildren().add(row);

                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        }

        updateStats();
        applySearch();
    }

    private void applySearch() {

        String search = searchField.getText();

        if (search == null) {
            search = "";
        }

        search = search.toLowerCase().trim();

        int visibleCount = 0;

        for (Node row : rowsBox.getChildren()) {

            String rowData = (String) row.getUserData();

            boolean matches = rowData != null
                    && rowData.toLowerCase().contains(search);

            row.setVisible(matches);
            row.setManaged(matches);

            if (matches) {
                visibleCount++;
            }
        }

        footerCount.setText(
                visibleCount + " of " + clientRows.size() + " clients"
        );
    }

}
