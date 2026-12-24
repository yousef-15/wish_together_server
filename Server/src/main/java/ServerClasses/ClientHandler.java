package ServerClasses;

import sharedClasses.Request;
import sharedClasses.Response;
import sharedClasses.RegisterRequest;
import sharedClasses.User;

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

    private final Socket clientSocket;
    private final UserServices userService;

    private ObjectOutputStream out;
    private ObjectInputStream in;

    private int authenticatedUserId = -1;

    private final ChatService chatService = new ChatService();

    public ClientHandler(Socket clientSocket) {
        this.clientSocket = clientSocket;
        this.userService = new UserServices();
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

                switch (request.getType()) {

                    case "Register":

                        RegisterRequest registerRequest
                                = (RegisterRequest) request.getData();

                        Response registerResponse
                                = userService.register(registerRequest.getUser());

                        sendObject(new Response(
                                request.getRequestId(),
                                registerResponse.getStatus(),
                                registerResponse.getData()
                        ));

                        break;

                    case "Login":

                        LoginRequest loginRequest
                                = (LoginRequest) request.getData();

                        Response loginResponse
                                = userService.login(loginRequest.getUser());

                        if ("LOGIN_SUCCESS".equals(loginResponse.getStatus())) {

                            User loggedInUser = (User) loginResponse.getData();

                            authenticatedUserId = loggedInUser.getUserId();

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

                    default:

                        sendObject(new Response(
                                request.getRequestId(),
                                "UNKNOWN_REQUEST",
                                null
                        ));

                        break;
                }
            }

        } catch (IOException | ClassNotFoundException ex) {
            ex.printStackTrace();
            System.out.println(
                    "Client disconnected: " + clientSocket.getRemoteSocketAddress()
            );

        } finally {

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

}
