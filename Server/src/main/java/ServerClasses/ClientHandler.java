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

import java.util.List;
import sharedClasses.ChatMessages;
import sharedClasses.ConversationInfo;
import sharedClasses.LoginRequest;
import sharedClasses.SendMessageRequest;

public class ClientHandler implements Runnable {

    private static final FriendServices friendService = new FriendServices();
    private static final FriendGiftService giftService = new FriendGiftService();
    private static final GiftNotifications giftNotifications = new GiftNotifications();
    private final Socket clientSocket;
    private final UserServices userService;
    private final ProductService productService;
    private final WishlistService wishlistService;

    private String loggedInEmail;
    private String loggedInUsername;

    private final ProfileServices profileService = new ProfileServices();

    // Set only after a successful login on this connection
    private int loggedInUserId = 0;

    private ObjectOutputStream out;
    private ObjectInputStream in;

    private int authenticatedUserId = -1;

    private final ChatService chatService = new ChatService();

    public ClientHandler(Socket clientSocket) {
        this.clientSocket = clientSocket;
        this.userService = new UserServices();
        this.productService = new ProductService();
        this.wishlistService = new WishlistService();
    }

    @Override
    public void run() {

        try {

            out = new ObjectOutputStream(clientSocket.getOutputStream());

            out.flush();

            in = new ObjectInputStream(clientSocket.getInputStream());

            while (true) {

                Object received = in.readObject();

                if (!(received instanceof Request)) {
                    sendObject(new Response(0, "INVALID_REQUEST", null));
                    continue;
                }

                Request request = (Request) received;
                System.out.println("Request received: " + request.getType());

                if (request.getType() == null) {
                    sendObject(new Response(
                            request.getRequestId(),
                            "INVALID_REQUEST",
                            null
                    ));
                    continue;
                }

                switch (request.getType()) {

                    case "Register":

                        if (!(request.getData() instanceof RegisterRequest)) {
                            sendObject(new Response(request.getRequestId(), "INVALID_REQUEST", null));
                            break;
                        }

                        RegisterRequest registerRequest = (RegisterRequest) request.getData();

                        if (registerRequest.getUser() == null) {
                            sendObject(new Response(request.getRequestId(), "INVALID_REQUEST", null));
                            break;
                        }

                        Response registerResponse = userService.register(registerRequest.getUser());

                        sendObject(new Response(
                                request.getRequestId(),
                                registerResponse.getStatus(),
                                registerResponse.getData()
                        ));

                        break;

                    case "Login":

                        if (!(request.getData() instanceof LoginRequest)) {
                            sendObject(new Response(request.getRequestId(), "INVALID_REQUEST", null));
                            break;
                        }

                        LoginRequest loginRequest = (LoginRequest) request.getData();

                        Response loginResponse = userService.login(loginRequest.getUser());

                        if ("LOGIN_SUCCESS".equals(loginResponse.getStatus())
                                && loginResponse.getData() instanceof User) {

                            User loggedInUser = (User) loginResponse.getData();

                            authenticatedUserId = loggedInUser.getUserId();
                            loggedInUserId = authenticatedUserId;
                            loggedInEmail = loggedInUser.getEmail();
                            loggedInUsername = loggedInUser.getUsername();

                            OnlineUsers.addUser(authenticatedUserId, this);
                        }

                        sendObject(new Response(
                                request.getRequestId(),
                                loginResponse.getStatus(),
                                loginResponse.getData()
                        ));

                        break;

                    case "SEND_MESSAGE":

                        handleSendMessage(request);

                        break;

                    case "GET_MESSAGES":

                        handleGetMessages(request);

                        break;
                    case "Get_Conversations":
                        System.out.println("GET_CONVERSATIONS received!");
                        if (authenticatedUserId == -1) {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "NOT_AUTHENTICATED",
                                    null
                            ));
                            break;
                        }

                        try {
                            List<ConversationInfo> conversations
                                    = chatService.getConversations(authenticatedUserId);
                            System.out.println("Conversations retrieved: " + conversations.size());

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "CONVERSATIONS_LOADED",
                                    conversations
                            ));

                        } catch (SQLException ex) {

                            ex.printStackTrace();

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "CONVERSATIONS_FAILED",
                                    null
                            ));
                        }

                        break;
                    case "Get_Gift_Chats":

                        if (authenticatedUserId == -1) {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "NOT_AUTHENTICATED",
                                    null
                            ));
                            break;
                        }

                        try {
                            List<HashMap<String, Object>> giftChats
                                    = chatService.getGiftChats(authenticatedUserId);

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "GIFT_CHATS_LOADED",
                                    giftChats
                            ));

                            System.out.println("Gift chats retrieved: " + giftChats.size());

                        } catch (SQLException ex) {
                            ex.printStackTrace();

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "GIFT_CHATS_FAILED",
                                    null
                            ));
                        }

                        break;
                    case "Get_Chat_Participants":
                        if (authenticatedUserId == -1) {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "NOT_AUTHENTICATED",
                                    null
                            ));
                            break;
                        }

                        try {
                            HashMap<?, ?> data = (HashMap<?, ?>) request.getData();

                            int chatId = (Integer) data.get("chatId");

                            List<HashMap<String, Object>> participants
                                    = chatService.getChatParticipantsInfo(
                                            chatId, authenticatedUserId
                                    );

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "CHAT_PARTICIPANTS_LOADED",
                                    participants
                            ));

                        } catch (Exception ex) {
                            ex.printStackTrace();

                            sendObject(new Response(
                                    request.getRequestId(),
                                    "CHAT_PARTICIPANTS_FAILED",
                                    null
                            ));
                        }
                        break;
                    case "GetProducts":

                        try {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "SUCCESS",
                                    productService.getProducts()
                            ));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
                        out.flush();
                        break;

                    case "GetWishlist":

                        try {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "SUCCESS",
                                    wishlistService.getWishlist(loggedInEmail)
                            ));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "DATABASE_ERROR",
                                    null
                            ));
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
                            sendObject(new Response(
                                    request.getRequestId(),
                                    added ? "SUCCESS" : "ALREADY_EXISTS",
                                    null
                            ));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            out.writeObject(new Response("DATABASE_ERROR", null));
                        }
                        out.flush();
                        break;

                    case "RemoveFromWishlist":

                        if (!(request.getData() instanceof Integer)) {
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "INVALID_REQUEST",
                                    null
                            ));
                            out.flush();
                            break;
                        }

                        try {
                            boolean removed = wishlistService.removeFromWishlist(
                                    loggedInEmail, (Integer) request.getData());
                            sendObject(new Response(
                                    request.getRequestId(),
                                    removed ? "SUCCESS" : "CANNOT_REMOVE",
                                    null
                            ));
                        } catch (SQLException ex) {
                            ex.printStackTrace();
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "DATABASE_ERROR",
                                    null
                            ));
                        }
                        out.flush();
                        break;
                    case "GetProfile":
                        // The id comes from the login, never from the client
                        if (loggedInUserId == 0) {
                            sendObject(new Response(request.getRequestId(), "NOT_LOGGED_IN", null));
                        } else {
                            Response profileResponse = profileService.getProfile(loggedInUserId);

                            sendObject(new Response(
                                    request.getRequestId(),
                                    profileResponse.getStatus(),
                                    profileResponse.getData()
                            ));
                        }
                        break;

                    case "UploadPicture":
                        if (loggedInUserId == 0) {
                            sendObject(new Response(request.getRequestId(), "NOT_LOGGED_IN", null));
                        } else {
                            Response pictureResponse = profileService.savePicture(
                                    loggedInUserId, (byte[]) request.getData()
                            );

                            sendObject(new Response(
                                    request.getRequestId(),
                                    pictureResponse.getStatus(),
                                    pictureResponse.getData()
                            ));
                        }

                        break;
                    case "GetFriendWishlist":
                    case "GetFriendGift":
                    case "Contribute":
                        // Always answer, otherwise the client waits forever
                        try {
                            Response giftResponse = handleGiftRequest(request);
                            sendObject(new Response(request.getRequestId(), giftResponse.getStatus(), giftResponse.getData()));
                        } catch (RuntimeException ex) {
                            ex.printStackTrace();
                            sendObject(new Response(
                                    request.getRequestId(),
                                    "SERVER_ERROR",
                                    null
                            ));
                        }
                        out.flush();
                        break;

                    default:
                        Response friendResponse = handleFriendRequest(request);

                        sendObject(new Response(
                                request.getRequestId(),
                                friendResponse.getStatus(),
                                friendResponse.getData()
                        ));
                        break;
                }
            }

        } catch (java.io.EOFException ex) {

            System.out.println("Client logged out: "
                    + clientSocket.getRemoteSocketAddress());

        } catch (IOException | ClassNotFoundException ex) {

            ex.printStackTrace();

            System.out.println("Client disconnected: "
                    + clientSocket.getRemoteSocketAddress());
        } finally {
            loggedInUserId = 0;
            loggedInEmail = null;

            if (authenticatedUserId != -1) {
                OnlineUsers.removeUser(authenticatedUserId, this);
            }

            try {
                clientSocket.close();
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private synchronized void sendObject(Object object) {
        try {
            out.writeObject(object);
            out.flush();
            out.reset();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public void sendMessage(ChatMessages message) {
        sendObject(message);
    }

    private void handleGetMessages(Request request) {

        if (authenticatedUserId == -1) {
            sendObject(new Response(
                    request.getRequestId(), "NOT_AUTHENTICATED", null));
            return;
        }

        if (!(request.getData() instanceof Integer)) {
            sendObject(new Response(
                    request.getRequestId(), "INVALID_REQUEST", null));
            return;
        }

        try {
            List<ChatMessages> messages = chatService.getMessages(
                    (Integer) request.getData(), authenticatedUserId);

            sendObject(new Response(
                    request.getRequestId(), "MESSAGES_LOADED", messages));

        } catch (SQLException ex) {
            ex.printStackTrace();
            sendObject(new Response(
                    request.getRequestId(), "MESSAGES_FAILED", null));
        }
    }

    private void handleSendMessage(Request request) {

        if (authenticatedUserId == -1) {
            sendObject(new Response(
                    request.getRequestId(),
                    "NOT_AUTHENTICATED",
                    null
            ));
            return;
        }

        if (!(request.getData() instanceof SendMessageRequest)) {
            sendObject(new Response(
                    request.getRequestId(),
                    "INVALID_REQUEST",
                    null
            ));
            return;
        }

        SendMessageRequest messageRequest
                = (SendMessageRequest) request.getData();

        try {

            ChatMessages message = chatService.saveMessage(
                    messageRequest.getChatId(),
                    authenticatedUserId,
                    messageRequest.getMessageText()
            );

            List<Integer> participants
                    = chatService.getChatParticipants(message.getChatId());

            // Deliver to other online participants
            for (int userId : participants) {

                if (userId == authenticatedUserId) {
                    continue;
                }

                ClientHandler receiver = OnlineUsers.getUser(userId);

                if (receiver != null) {
                    receiver.sendMessage(message);
                }
            }

            sendObject(new Response(
                    request.getRequestId(),
                    "MESSAGE_SENT",
                    message
            ));

        } catch (SQLException ex) {

            ex.printStackTrace();

            sendObject(new Response(
                    request.getRequestId(),
                    "MESSAGE_FAILED",
                    null
            ));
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

    public String getUsername() {
        return loggedInUsername;
    }

    public String getClientIP() {
        return clientSocket.getInetAddress().getHostAddress();
    }

    public void disconnect() {
        try {
            clientSocket.close();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

}
