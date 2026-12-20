
package ServerClasses;

import sharedClasses.Request;
import sharedClasses.Response;
import sharedClasses.RegisterRequest;
import sharedClasses.User;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import sharedClasses.LoginRequest;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final UserServices userService;

    public ClientHandler(Socket clientSocket) {
        this.clientSocket = clientSocket;
        this.userService = new UserServices();
    }

    @Override
    public void run() {

        try {

            // Create output stream first
            ObjectOutputStream out =
                    new ObjectOutputStream(clientSocket.getOutputStream());
            out.flush();

            ObjectInputStream in =
                    new ObjectInputStream(clientSocket.getInputStream());

            while (true) {

                // Receive request
                Object received = in.readObject();

                if (!(received instanceof Request)) {
                    out.writeObject(new Response("INVALID_REQUEST", null));
                    out.flush();
                    continue;
                }

                Request request = (Request) received;

                switch (request.getType()) {

                    case "Register":

                        if (!(request.getData() instanceof RegisterRequest)) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }

                        RegisterRequest registerRequest =
                                (RegisterRequest) request.getData();

                        User user = registerRequest.getUser();

                        Response registerResponse =
                                userService.register(user);

                        out.writeObject(registerResponse);
                        out.flush();

                        break;
                    case "Login":
                        if (!(request.getData() instanceof LoginRequest)) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }
                        LoginRequest loginRequest = (LoginRequest) request.getData();
                        User loginUser = loginRequest.getUser();
                        Response loginResponse = userService.login(loginUser);
                        out.writeObject(loginResponse);
                        out.flush();
                        break;

                    default:

                        out.writeObject(
                                new Response("UNKNOWN_REQUEST", null)
                        );

                        out.flush();

                        break;
                }
            }

        } catch (IOException | ClassNotFoundException ex) {

            System.out.println("Client disconnected.");

        } finally {

            try {
                clientSocket.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }
}
