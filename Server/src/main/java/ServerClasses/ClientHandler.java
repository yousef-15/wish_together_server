package ServerClasses;

import sharedClasses.Request;
import sharedClasses.Response;
import sharedClasses.RegisterRequest;
import sharedClasses.LoginRequest;
import sharedClasses.User;

import java.math.BigDecimal;
import java.util.HashMap;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.sql.SQLException;

public class ClientHandler implements Runnable {

    private static final FriendServices friendService = new FriendServices();
    private static final FriendGiftService giftService = new FriendGiftService();
    private static final GiftNotifications giftNotifications = new GiftNotifications();
    private final Socket clientSocket;
    private final UserServices userService;
    private final ProductService productService;
    private final WishlistService wishlistService;

    private String loggedInEmail;

    private final ProfileServices profileService = new ProfileServices();

    // Set only after a successful login on this connection
    private int loggedInUserId = 0;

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
                        loggedInEmail = null;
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
                            loggedInEmail = loggedInUser.getEmail();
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

                    case "GetFriendWishlist":
                    case "GetFriendGift":
                    case "Contribute":
                        // Always answer, otherwise the client waits forever
                        try {
                            out.writeObject(handleGiftRequest(request));
                        } catch (RuntimeException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("SERVER_ERROR", null));
                        }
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
            loggedInEmail = null;

            try {
                clientSocket.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private Response handleGiftRequest(Request request) {
        if (loggedInUserId <= 0) {
            return new Response("LOGIN_REQUIRED", null);
        }
        Object data = request.getData();

        if ("Contribute".equals(request.getType())) {
            if (data instanceof HashMap) {
                Object itemId = ((HashMap<?, ?>) data).get("itemId");
                Object amount = ((HashMap<?, ?>) data).get("amount");
                if (itemId instanceof Integer && amount instanceof BigDecimal) {
                    return FriendGiftService.contribute(
                            loggedInUserId, (Integer) itemId, (BigDecimal) amount);
                }
            }
        } else if (data instanceof Integer) {
            return "GetFriendWishlist".equals(request.getType())
                    ? giftService.getFriendWishlist(loggedInUserId, (Integer) data)
                    : giftService.getFriendGift(loggedInUserId, (Integer) data);
        }
        return new Response("INVALID_REQUEST", null);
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
            case "OpenGiftNotification":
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
            case "OpenGiftNotification":
                return giftNotifications.open(loggedInUserId, (Integer) data);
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
