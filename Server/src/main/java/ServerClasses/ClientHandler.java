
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

    private static final FriendServices friendService = new FriendServices();
    private final Socket clientSocket;
    private final UserServices userService;
    private int loggedInUserId;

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

                if (request.getType() == null) {
                    out.writeObject(new Response("INVALID_REQUEST", null));
                    out.flush();
                    continue;
                }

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

                        if (user == null) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }

                        Response registerResponse =
                                userService.register(user);

                        out.writeObject(registerResponse);
                        out.flush();

                        break;
                    case "Login":
                        loggedInUserId = 0;
                        if (!(request.getData() instanceof LoginRequest)) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }
                        LoginRequest loginRequest = (LoginRequest) request.getData();
                        User loginUser = loginRequest.getUser();
                        if (loginUser == null) {
                            out.writeObject(new Response("INVALID_REQUEST", null));
                            out.flush();
                            break;
                        }

                        Response loginResponse = userService.login(loginUser);

                        if ("LOGIN_SUCCESS".equals(loginResponse.getStatus())
                                && loginResponse.getData() instanceof User) {
                            User loggedInUser = (User) loginResponse.getData();
                            loggedInUserId = loggedInUser.getUserId();
                        }

                        out.writeObject(loginResponse);
                        out.flush();
                        break;

                    default:
                        out.writeObject(handleFriendRequest(request));
                        out.flush();
                        break;
                }
            }

        } catch (IOException | ClassNotFoundException ex) {
            System.out.println("Client disconnected.");

        } finally {
            loggedInUserId = 0;

            try {
                clientSocket.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private Response handleFriendRequest(Request request) {

        Object data = request.getData();
        String type = request.getType();

        switch (type) {
            case "SearchUsers":
                if (!(data instanceof String)) {
                    return new Response("INVALID_REQUEST", null);
                }
                break;

            case "SendFriendRequest":
            case "AcceptFriendRequest":
            case "DeclineFriendRequest":
            case "CancelFriendRequest":
            case "RemoveFriend":
            case "OpenFriendNotification":
                if (!(data instanceof Integer)) {
                    return new Response("INVALID_REQUEST", null);
                }
                break;

            case "GetFriends":
            case "GetReceivedRequests":
            case "GetSentRequests":
            case "GetFriendNotifications":
            case "GetUnreadFriendCount":
            case "MarkAllFriendNotificationsRead":
                if (data != null) {
                    return new Response("INVALID_REQUEST", null);
                }
                break;

            default:
                return new Response("UNKNOWN_REQUEST", null);
        }

        if (loggedInUserId <= 0) {
            return new Response("LOGIN_REQUIRED", null);
        }

        switch (type) {
            case "SearchUsers":
                return friendService.searchUsers(loggedInUserId, (String) data);
            case "SendFriendRequest":
                return friendService.sendFriendRequest(loggedInUserId, (Integer) data);
            case "AcceptFriendRequest":
                return friendService.acceptFriendRequest(loggedInUserId, (Integer) data);
            case "DeclineFriendRequest":
                return friendService.declineFriendRequest(loggedInUserId, (Integer) data);
            case "CancelFriendRequest":
                return friendService.cancelFriendRequest(loggedInUserId, (Integer) data);
            case "RemoveFriend":
                return friendService.removeFriend(loggedInUserId, (Integer) data);
            case "OpenFriendNotification":
                return friendService.openFriendNotification(loggedInUserId, (Integer) data);
            case "GetFriends":
                return friendService.getFriends(loggedInUserId);
            case "GetReceivedRequests":
                return friendService.getReceivedRequests(loggedInUserId);
            case "GetSentRequests":
                return friendService.getSentRequests(loggedInUserId);
            case "GetFriendNotifications":
                return friendService.getFriendNotifications(loggedInUserId);
            case "GetUnreadFriendCount":
                return friendService.getUnreadFriendCount(loggedInUserId);
            case "MarkAllFriendNotificationsRead":
                return friendService.markAllFriendNotificationsRead(loggedInUserId);
            default:
                return new Response("UNKNOWN_REQUEST", null);
        }
    }
}
