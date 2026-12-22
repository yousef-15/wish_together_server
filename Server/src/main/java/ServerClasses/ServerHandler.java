/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ServerClasses;

import com.mycompany.server.MainLayoutController;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import javafx.application.Platform;

/**
 *
 * @author HP
 */
public class ServerHandler {
    private ServerSocket serverSocket;
    private Thread serverThread;
    private volatile boolean running = false;
    private final int port;
    
    public ServerHandler(int port) {
        this.port = port;
    }
    
    private void stopServerRunning(){
        running = false;

        Platform.runLater(() ->
            MainLayoutController.running.set(false)
        );
    }
    
    public synchronized void startServer(){
        try {
            if(running)return;
            
            serverSocket = new ServerSocket(port);
            running = true;
            
            Platform.runLater(() -> {
                MainLayoutController.running.set(true);
            });
            
            serverThread = new Thread(()-> {
                while (running) {

                    try {

                        Socket clientSocket = serverSocket.accept();

                        System.out.println("Client connected!");
                        System.out.println("Client connected: " + clientSocket.getRemoteSocketAddress());

                        ClientHandler handler =
                                new ClientHandler(clientSocket);

                        Thread clientThread = new Thread(handler);
                        clientThread.start();

                    } catch (IOException ex) {

                        if (running) {
                            System.getLogger(
                                    ServerHandler.class.getName()
                            ).log(System.Logger.Level.ERROR,
                                    "Error accepting client", ex);
                        }
                        break;
                    }
                }
                // for exits unexpectedly
                stopServerRunning();
                  
            });
            
            
            serverThread.start();
        } catch (IOException ex) {
            stopServerRunning();
            System.getLogger(ServerHandler.class.getName()).log(System.Logger.Level.ERROR, "Could not start server on port " + port, ex);
        }
    }
    
    
    public synchronized void stopServer(){
        if(!running)return;
        stopServerRunning();
        if(serverSocket != null && !serverSocket.isClosed()){
            try {
                serverSocket.close();
            } catch (IOException ex) {
                System.getLogger(ServerHandler.class.getName()).log(System.Logger.Level.ERROR, "Error stopping server", ex);
            }
        }
    }
    
    public boolean isRunning(){
        return running;
    }
    
    public int getPort() {
        return port;
    }
}
