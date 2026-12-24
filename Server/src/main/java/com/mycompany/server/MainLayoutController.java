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

import ServerClasses.ServerHandler;
import java.net.InetAddress;
import java.net.UnknownHostException;

import java.io.IOException;
 
public class MainLayoutController {

    
    public static final BooleanProperty running = new SimpleBooleanProperty(false);
     
    public static final IntegerProperty clients = new SimpleIntegerProperty(0);
    
    private static final int SERVER_PORT = 5005;

    private ServerHandler serverHandler;

    private String serverIP;
    
    private static MainLayoutController instance;
    public static MainLayoutController get() { return instance; }

    @FXML private Label serverStatusPill, statusBarServer, statusBarClients;
    @FXML private ToggleButton navServerControl, navClients, navProducts;
    @FXML private StackPane contentHost, modalLayer;
    @FXML private VBox disconnectDialog, stopDialog;
    @FXML private Text clientName, clientCount;

    private Node serverControlPage, connectedClientsPage;
    private Runnable pendingConfirm;
    
    
    private String getLocalIPAddress() {
        try {
            return InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            return "Unknown";
        }
    }
    
    public void startServer() {
        serverHandler.startServer();
    }

    public void stopServer() {
        serverHandler.stopServer();
    }
    

    @FXML
    public void initialize() {
        instance = this;
        serverHandler = new ServerHandler(SERVER_PORT);
        serverIP = getLocalIPAddress();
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

        showServerControl();            
    }


    @FXML
    public void showServerControl() {
        contentHost.getChildren().setAll(serverControlPage);
        navServerControl.setSelected(true); 
    }

    @FXML
    public void showClients() {
        contentHost.getChildren().setAll(connectedClientsPage);
        navClients.setSelected(true);
    }

    @FXML
    public void showProducts() {
        try {
            // loaded again every time, so it reads fresh data from the database
            Node page = App.loader("Products").load();
            contentHost.getChildren().setAll(page);
            navProducts.setSelected(true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void showAddProduct() {
        try {
            
            Node page = App.loader("AddProduct").load();
            contentHost.getChildren().setAll(page);
            navProducts.setSelected(true);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /* ================= Dialogs ================= */

    public void askStop(Runnable onConfirm) {
        clientCount.setText(clients.get() + " connected clients");
        openModal(stopDialog, onConfirm);
    }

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

        serverStatusPill.getStyleClass().removeAll(
            "pill-running", "pill-stopped"
        );

        serverStatusPill.getStyleClass().add(
            on ? "pill-running" : "pill-stopped"
        );

        statusBarServer.setText(
            (on ? "● Server online" : "● Server offline")
            + " · " + serverIP + ":" + SERVER_PORT
        );
    }

    private void updateClientsLabel(int n) {
        statusBarClients.setText("☺ " + n + " connected clients");
    }
    
    public String getServerIP() {
        return serverIP;
    }

    public int getServerPort() {
        return SERVER_PORT;
    }
}