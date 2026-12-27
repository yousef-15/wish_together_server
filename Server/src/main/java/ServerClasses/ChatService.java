package ServerClasses;

import sharedClasses.ChatMessages;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import sharedClasses.ConversationInfo;

public class ChatService {

    public ChatMessages saveMessage(
            int chatId,
            int senderId,
            String messageText) throws SQLException {

        String checkQuery
                = "SELECT 1 FROM ChatParticipants "
                + "WHERE chat_id = ? AND user_id = ?";

        String insertQuery
                = "INSERT INTO ChatMessages "
                + "(chat_id, sender_id, message_text, sent_at) "
                + "VALUES (?, ?, ?, CURRENT_TIMESTAMP)";

        try (Connection con = DatabaseConnection.getConnection()) {

            // Check if sender belongs to this chat
            try (PreparedStatement ps = con.prepareStatement(checkQuery)) {

                ps.setInt(1, chatId);
                ps.setInt(2, senderId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException(
                                "Sender is not a participant in this chat."
                        );
                    }
                }
            }

            // Save message
            try (PreparedStatement ps = con.prepareStatement(insertQuery)) {

                ps.setInt(1, chatId);
                ps.setInt(2, senderId);
                ps.setString(3, messageText);

                ps.executeUpdate();
            }

            // Get generated message ID
            int messageId;

            try (PreparedStatement ps
                    = con.prepareStatement("VALUES IDENTITY_VAL_LOCAL()")) {

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new SQLException("Could not retrieve message ID.");
                    }

                    messageId = rs.getInt(1);
                }
            }

            // Retrieve the saved timestamp
            String selectQuery
                    = "SELECT sent_at FROM ChatMessages WHERE message_id = ?";

            try (PreparedStatement ps = con.prepareStatement(selectQuery)) {

                ps.setInt(1, messageId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        Timestamp timestamp = rs.getTimestamp("sent_at");

                        return new ChatMessages(
                                messageId,
                                chatId,
                                senderId,
                                messageText,
                                timestamp.toLocalDateTime()
                        );
                    }
                }
            }
        }

        throw new SQLException("Could not retrieve saved message.");
    }

    public List<Integer> getChatParticipants(int chatId)
            throws SQLException {

        List<Integer> participants = new ArrayList<>();

        String query
                = "SELECT user_id FROM ChatParticipants WHERE chat_id = ?";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, chatId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    participants.add(rs.getInt("user_id"));
                }
            }
        }

        return participants;
    }

    public List<ChatMessages> getMessages(int chatId, int userId)
            throws SQLException {

        // The join makes sure only a participant can read this chat
        String query
                = "SELECT m.message_id, m.sender_id, m.message_text, m.sent_at "
                + "FROM ChatMessages m "
                + "JOIN ChatParticipants p ON m.chat_id = p.chat_id "
                + "WHERE m.chat_id = ? AND p.user_id = ? "
                + "ORDER BY m.sent_at, m.message_id";

        List<ChatMessages> messages = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, chatId);
            ps.setInt(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp sentAt = rs.getTimestamp("sent_at");

                    messages.add(new ChatMessages(
                            rs.getInt("message_id"),
                            chatId,
                            rs.getInt("sender_id"),
                            rs.getString("message_text"),
                            sentAt == null ? null : sentAt.toLocalDateTime()
                    ));
                }
            }
        }

        return messages;
    }

    public List<ConversationInfo> getConversations(int userId)
            throws SQLException {

        System.out.println("========== GET CONVERSATIONS ==========");
        System.out.println("Current user ID: " + userId);

        List<ConversationInfo> conversations = new ArrayList<>();

        String friendsQuery
                = "SELECT "
                + "CASE WHEN user1_id = ? THEN user2_id ELSE user1_id END AS friend_id "
                + "FROM Friendships "
                + "WHERE user1_id = ? OR user2_id = ?";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try (PreparedStatement ps = con.prepareStatement(friendsQuery)) {

                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.setInt(3, userId);

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        int friendId = rs.getInt("friend_id");

                        int chatId = getOrCreatePrivateChat(
                                con, userId, friendId
                        );

                        String userQuery
                                = "SELECT username, profile_picture "
                                + "FROM Users WHERE user_id = ?";

                        try (PreparedStatement userPs
                                = con.prepareStatement(userQuery)) {

                            userPs.setInt(1, friendId);

                            try (ResultSet userRs = userPs.executeQuery()) {

                                if (userRs.next()) {

                                    conversations.add(
                                            new ConversationInfo(
                                                    chatId,
                                                    friendId,
                                                    userRs.getString("username"),
                                                    userRs.getString("profile_picture"),
                                                    OnlineUsers.getUser(friendId) != null
                                            )
                                    );
                                }
                            }
                        }
                    }
                }
            }

            con.commit();

        } catch (SQLException ex) {
            throw ex;
        }

        return conversations;
    }

    private int getOrCreatePrivateChat(
            Connection con,
            int user1,
            int user2) throws SQLException {

        String findQuery
                = "SELECT cr.chat_id "
                + "FROM ChatRooms cr "
                + "JOIN ChatParticipants cp1 ON cr.chat_id = cp1.chat_id "
                + "JOIN ChatParticipants cp2 ON cr.chat_id = cp2.chat_id "
                + "WHERE cr.type = 'private' "
                + "AND cr.is_active = 1 "
                + "AND cp1.user_id = ? "
                + "AND cp2.user_id = ?";

        try (PreparedStatement ps = con.prepareStatement(findQuery)) {

            ps.setInt(1, user1);
            ps.setInt(2, user2);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return rs.getInt("chat_id");
                }
            }
        }

        // No private chat exists, so create one.
        String insertRoom
                = "INSERT INTO ChatRooms (type, is_active) "
                + "VALUES ('private', 1)";

        try (PreparedStatement ps = con.prepareStatement(insertRoom)) {
            ps.executeUpdate();
        }

        int chatId;

        try (PreparedStatement ps
                = con.prepareStatement("VALUES IDENTITY_VAL_LOCAL()"); ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {
                throw new SQLException("Could not retrieve chat ID.");
            }

            chatId = rs.getInt(1);
        }

        String insertParticipant
                = "INSERT INTO ChatParticipants (chat_id, user_id) "
                + "VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(insertParticipant)) {

            ps.setInt(1, chatId);
            ps.setInt(2, user1);
            ps.executeUpdate();

            ps.setInt(1, chatId);
            ps.setInt(2, user2);
            ps.executeUpdate();
        }

        return chatId;
    }

    public int getOrCreateGiftChat(Connection con, int itemId, int ownerId)
            throws SQLException {

        int chatId;

        String findQuery
                = "SELECT CHAT_ID FROM CHATROOMS "
                + "WHERE TYPE = 'gift_coordination' "
                + "AND ITEM_ID = ? AND IS_ACTIVE = 1";

        try (PreparedStatement ps = con.prepareStatement(findQuery)) {
            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    chatId = rs.getInt("CHAT_ID");
                } else {
                    String insertQuery
                            = "INSERT INTO CHATROOMS (TYPE, ITEM_ID, IS_ACTIVE) "
                            + "VALUES ('gift_coordination', ?, 1)";

                    try (PreparedStatement insert = con.prepareStatement(insertQuery)) {
                        insert.setInt(1, itemId);
                        insert.executeUpdate();
                    }

                    try (PreparedStatement idPs
                            = con.prepareStatement("VALUES IDENTITY_VAL_LOCAL()"); ResultSet idRs = idPs.executeQuery()) {

                        if (!idRs.next()) {
                            throw new SQLException("Could not retrieve gift chat ID.");
                        }

                        chatId = idRs.getInt(1);
                    }
                }
            }
        }

        // Get all contributors, excluding the wishlist owner.
        String contributorsQuery
                = "SELECT DISTINCT BUYER_ID FROM CONTRIBUTIONS "
                + "WHERE ITEM_ID = ? AND BUYER_ID <> ?";

        String insertParticipant
                = "INSERT INTO CHATPARTICIPANTS (CHAT_ID, USER_ID) VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(contributorsQuery)) {
            ps.setInt(1, itemId);
            ps.setInt(2, ownerId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int contributorId = rs.getInt("BUYER_ID");

                    try (PreparedStatement check = con.prepareStatement(
                            "SELECT 1 FROM CHATPARTICIPANTS "
                            + "WHERE CHAT_ID = ? AND USER_ID = ?")) {

                        check.setInt(1, chatId);
                        check.setInt(2, contributorId);

                        try (ResultSet participant = check.executeQuery()) {
                            if (!participant.next()) {
                                try (PreparedStatement insert
                                        = con.prepareStatement(insertParticipant)) {

                                    insert.setInt(1, chatId);
                                    insert.setInt(2, contributorId);
                                    insert.executeUpdate();
                                }
                            }
                        }
                    }
                }
            }
        }

        return chatId;
    }

    public ArrayList<HashMap<String, Object>> getGiftChats(int userId)
            throws SQLException {

        ArrayList<HashMap<String, Object>> giftChats = new ArrayList<>();

        String query
                = "SELECT C.CHAT_ID, C.ITEM_ID, P.NAME, P.IMAGE_URL, "
                + "U.USERNAME AS OWNER_NAME "
                + "FROM CHATROOMS C "
                + "JOIN CHATPARTICIPANTS CP ON C.CHAT_ID = CP.CHAT_ID "
                + "JOIN WISHLISTITEMS WI ON C.ITEM_ID = WI.ITEM_ID "
                + "JOIN WISHLISTS W ON WI.WISHLIST_ID = W.WISHLIST_ID "
                + "JOIN USERS U ON W.USER_ID = U.USER_ID "
                + "JOIN PRODUCTS P ON WI.PRODUCT_ID = P.PRODUCT_ID "
                + "WHERE C.TYPE = 'gift_coordination' "
                + "AND C.IS_ACTIVE = 1 "
                + "AND CP.USER_ID = ?";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, userId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    HashMap<String, Object> chat = new HashMap<>();

                    chat.put("chatId", rs.getInt("CHAT_ID"));
                    chat.put("itemId", rs.getInt("ITEM_ID"));
                    chat.put("productName", rs.getString("NAME"));
                    chat.put("imagePath", rs.getString("IMAGE_URL"));
                    chat.put("ownerName", rs.getString("OWNER_NAME"));

                    giftChats.add(chat);
                }
            }
        }

        return giftChats;
    }

    public ArrayList<HashMap<String, Object>> getChatParticipantsInfo(
            int chatId, int requestingUserId) throws SQLException {

        ArrayList<HashMap<String, Object>> participants = new ArrayList<>();

        String query
                = "SELECT U.USER_ID, U.USERNAME, U.PROFILE_PICTURE "
                + "FROM CHATPARTICIPANTS CP "
                + "JOIN USERS U ON CP.USER_ID = U.USER_ID "
                + "WHERE CP.CHAT_ID = ? "
                + "AND EXISTS ("
                + "SELECT 1 FROM CHATPARTICIPANTS "
                + "WHERE CHAT_ID = ? AND USER_ID = ?)";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, chatId);
            ps.setInt(2, chatId);
            ps.setInt(3, requestingUserId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HashMap<String, Object> participant = new HashMap<>();

                    participant.put("userId", rs.getInt("USER_ID"));
                    participant.put("username", rs.getString("USERNAME"));
                    participant.put("profilePicture",
                            rs.getString("PROFILE_PICTURE"));

                    participants.add(participant);
                }
            }
        }

        return participants;
    }

}
