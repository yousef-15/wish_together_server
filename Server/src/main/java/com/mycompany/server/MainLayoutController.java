package com.mycompany.server;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.io.IOException;
 
public class MainLayoutController {

    
    public static final BooleanProperty running = new SimpleBooleanProperty(true);
     
    public static final IntegerProperty clients = new SimpleIntegerProperty(0);

    private static final String ADDRESS = "192.168.1.100:8080";

    private static MainLayoutController instance;
    public static MainLayoutController get() { return instance; }

    @FXML private Label serverStatusPill, statusBarServer, statusBarClients;
    @FXML private ToggleButton navServerControl, navClients;
    @FXML private StackPane contentHost, modalLayer;
    @FXML private VBox disconnectDialog, stopDialog;
    @FXML private Text clientName, clientCount;

    private Node serverControlPage, connectedClientsPage;
    private Runnable pendingConfirm;

    @FXML
    public void initialize() {
        instance = this;
        try {
            serverControlPage     = App.loader("ServerControl").load();
            connectedClientsPage  = App.loader("ConnectedClients").load();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        running.addListener((o, was, on) -> updateShell(on));
        clients.addListener((o, was, n) -> updateClientsLabel(n.intValue()));
        updateShell(running.get());
        updateClientsLabel(clients.get());

        showServerControl();            // الصفحة الافتراضية
    }

    /* ================= Navigation (أزرار الـ sidebar) ================= */

    @FXML
    public void showServerControl() {
        contentHost.getChildren().setAll(serverControlPage);
        navServerControl.setSelected(true);     // الزرار يفضل متحدد حتى لو اتداس تاني
    }

    @FXML
    public void showClients() {
        contentHost.getChildren().setAll(connectedClientsPage);
        navClients.setSelected(true);
    }

    /* ================= Dialogs ================= */

    /** بيتنادى من ServerControl لما تدوسي Stop Server */
    public void askStop(Runnable onConfirm) {
        clientCount.setText(clients.get() + " connected clients");
        openModal(stopDialog, onConfirm);
    }

    /** بيتنادى من ClientRow لما تدوسي Disconnect */
    public void askDisconnect(String who, Runnable onConfirm) {
        clientName.setText(who);
        openModal(disconnectDialog, onConfirm);
    }

    private void openModal(Node dialog, Runnable onConfirm) {
        pendingConfirm = onConfirm;
        for (Node n : new Node[]{stopDialog, disconnectDialog}) {
            n.setVisible(n == dialog);
            n.setManaged(n == dialog);
        }
        modalLayer.setVisible(true);
        modalLayer.setManaged(true);
    }

    
    @FXML
    public void closeModal() {
        modalLayer.setVisible(false);
        modalLayer.setManaged(false);
        pendingConfirm = null;
    }

     
    @FXML
    private void onConfirm() {
        Runnable action = pendingConfirm;
        closeModal();
        if (action != null) action.run();
    }

    /* ================= Shell ================= */

    private void updateShell(boolean on) {
        serverStatusPill.setText(on ? "● Server Running" : "● Server Stopped");
        serverStatusPill.getStyleClass().removeAll("pill-running", "pill-stopped");
        serverStatusPill.getStyleClass().add(on ? "pill-running" : "pill-stopped");
        statusBarServer.setText((on ? "● Server online" : "● Server offline") + " · " + ADDRESS);
    }

    private void updateClientsLabel(int n) {
        statusBarClients.setText("☺ " + n + " connected clients");
    }
}
