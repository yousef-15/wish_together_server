package ServerClasses;

import sharedClasses.Request;
import sharedClasses.Response;
import sharedClasses.RegisterRequest;
import sharedClasses.LoginRequest;
import sharedClasses.User;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;

public class ClientHandler implements Runnable {

    private final Socket clientSocket;
    private final UserServices userService;
    private final ProductService productService;
    private final WishlistService wishlistService;

    private String loggedInEmail;

    public ClientHandler(Socket clientSocket) {
        this.clientSocket = clientSocket;
        this.userService = new UserServices();
        this.productService = new ProductService();
        this.wishlistService = new WishlistService();
    }

    @Override
    public void run() {

        try {

            ObjectOutputStream out =
                    new ObjectOutputStream(clientSocket.getOutputStream());
            out.flush();

            ObjectInputStream in =
                    new ObjectInputStream(clientSocket.getInputStream());

            while (true) {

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
                            loggedInEmail = loginUser.getEmail();
                        }

                        out.writeObject(loginResponse);
                        out.flush();
                        break;

                    case "GetProducts":

                        try {
                            out.writeObject(new Response("SUCCESS",
                                    productService.getProducts()));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
                        out.flush();
                        break;

                    case "GetWishlist":

                        try {
                            out.writeObject(new Response("SUCCESS",
                                    wishlistService.getWishlist(loggedInEmail)));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
                        out.flush();
                        break;

                    case "AddToWishlist":

                        if (!(request.getData() instanceof Integer)) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }

                        try {
                            int productId = (Integer) request.getData();
                            boolean added = wishlistService.addToWishlist(
                                    loggedInEmail, productId);
                            out.writeObject(new Response(
                                    added ? "SUCCESS" : "ALREADY_EXISTS", null));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
                        out.flush();
                        break;

                    case "RemoveFromWishlist":

                        if (!(request.getData() instanceof Integer)) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }

                        try {
                            boolean removed = wishlistService.removeFromWishlist(
                                    loggedInEmail, (Integer) request.getData());
                            out.writeObject(new Response(
                                    removed ? "SUCCESS" : "CANNOT_REMOVE", null));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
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