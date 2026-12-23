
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

    private final ProfileServices profileService = new ProfileServices();

    // Set only after a successful login on this connection
    private int loggedInUserId = 0;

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
                        if ("LOGIN_SUCCESS".equals(loginResponse.getStatus())) {
                            loggedInUserId = ((User) loginResponse.getData()).getUserId();
                        }
                        out.writeObject(loginResponse);
                        out.flush();
                        break;

                    case "GetProfile":
                        // The id comes from the login, never from the client
                        out.writeObject(loggedInUserId == 0
                                ? new Response("NOT_LOGGED_IN", null)
                                : profileService.getProfile(loggedInUserId));
                        out.flush();
                        break;

                    case "UploadPicture":
                        out.writeObject(loggedInUserId == 0
                                ? new Response("NOT_LOGGED_IN", null)
                                : profileService.savePicture(loggedInUserId, (byte[]) request.getData()));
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
