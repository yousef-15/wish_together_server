package ServerClasses;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import sharedClasses.FriendUser;
import sharedClasses.Response;

public class FriendServices {

    private FriendUser readUser(Connection con, ResultSet rs) throws SQLException {
        int id = rs.getInt("USER_ID");
        return new FriendUser(id, rs.getString("USERNAME"), ProfileServices.loadPicture(con, id));
    }

    public Response searchUsers(int loggedInUserId, String username) {

        ArrayList<FriendUser> users = new ArrayList<>();

        if (loggedInUserId <= 0 || username == null) {
            return new Response("SEARCH_USERS_FAILED", null);
        }

        username = username.trim().toLowerCase();

        if (username.isEmpty() || username.length() > 50) {
            return new Response("SEARCH_USERS_SUCCESS", users);
        }

        String query
                = "SELECT U.USER_ID, U.USERNAME FROM USERS U "
                + "WHERE LOWER(U.USERNAME) LIKE ? ESCAPE '!' "
                + "AND U.USER_ID <> ? "
                + "AND NOT EXISTS ("
                + "SELECT 1 FROM FRIENDSHIPS F "
                + "WHERE (F.USER1_ID = ? AND F.USER2_ID = U.USER_ID) "
                + "OR (F.USER2_ID = ? AND F.USER1_ID = U.USER_ID)) "
                + "AND NOT EXISTS ("
                + "SELECT 1 FROM FRIENDREQUESTS R "
                + "WHERE R.STATUS = 'pending' "
                + "AND ((R.SENDER_ID = ? AND R.RECEIVER_ID = U.USER_ID) "
                + "OR (R.RECEIVER_ID = ? AND R.SENDER_ID = U.USER_ID))) "
                + "ORDER BY CASE "
                + "WHEN LOWER(U.USERNAME) = ? THEN 1 "
                + "WHEN LOWER(U.USERNAME) LIKE ? ESCAPE '!' THEN 2 "
                + "WHEN LOWER(U.USERNAME) LIKE ? ESCAPE '!' THEN 3 "
                + "ELSE 4 END, LOWER(U.USERNAME), U.USERNAME";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            String searchText = username.replace("!", "!!")
                    .replace("%", "!%").replace("_", "!_");

            String pattern = "%" + searchText + "%";
            if (username.length() >= 3) {
                pattern = "%";
                for (int i = 0; i < username.length(); i++) {
                    char c = username.charAt(i);
                    if (c == '!' || c == '%' || c == '_') {
                        pattern += "!";
                    }
                    pattern += c + "%";
                }
            }

            ps.setString(1, pattern);
            ps.setInt(2, loggedInUserId);
            ps.setInt(3, loggedInUserId);
            ps.setInt(4, loggedInUserId);
            ps.setInt(5, loggedInUserId);
            ps.setInt(6, loggedInUserId);
            ps.setString(7, username);
            ps.setString(8, searchText + "%");
            ps.setString(9, "%" + searchText + "%");

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    users.add(readUser(con, rs));
                }
            }

            return new Response("SEARCH_USERS_SUCCESS", users);

        } catch (SQLException ex) {

            ex.printStackTrace();
            return new Response("SEARCH_USERS_FAILED", null);
        }
    }

    public synchronized Response sendFriendRequest(int loggedInUserId, int receiverId) {

        if (loggedInUserId <= 0 || receiverId <= 0 || loggedInUserId == receiverId) {
            return new Response("INVALID_FRIEND_REQUEST", null);
        }

        String userQuery
                = "SELECT 1 FROM USERS S, USERS R "
                + "WHERE S.USER_ID = ? AND R.USER_ID = ?";

        String friendQuery
                = "SELECT 1 FROM FRIENDSHIPS "
                + "WHERE (USER1_ID = ? AND USER2_ID = ?) "
                + "OR (USER1_ID = ? AND USER2_ID = ?)";

        String requestQuery
                = "SELECT REQUEST_ID, SENDER_ID FROM FRIENDREQUESTS "
                + "WHERE STATUS = 'pending' "
                + "AND ((SENDER_ID = ? AND RECEIVER_ID = ?) "
                + "OR (SENDER_ID = ? AND RECEIVER_ID = ?))";

        String insertQuery
                = "INSERT INTO FRIENDREQUESTS (SENDER_ID, RECEIVER_ID) "
                + "VALUES (?, ?)";

        try (Connection con = DatabaseConnection.getConnection()) {

            try (PreparedStatement ps = con.prepareStatement(userQuery)) {
                ps.setInt(1, loggedInUserId);
                ps.setInt(2, receiverId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new Response("USER_NOT_FOUND", null);
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(friendQuery)) {
                ps.setInt(1, loggedInUserId);
                ps.setInt(2, receiverId);
                ps.setInt(3, receiverId);
                ps.setInt(4, loggedInUserId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return new Response("ALREADY_FRIENDS", null);
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(requestQuery)) {
                ps.setInt(1, loggedInUserId);
                ps.setInt(2, receiverId);
                ps.setInt(3, receiverId);
                ps.setInt(4, loggedInUserId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int requestId = rs.getInt("REQUEST_ID");

                        if (rs.getInt("SENDER_ID") == loggedInUserId) {
                            return new Response("FRIEND_REQUEST_PENDING", requestId);
                        }

                        return new Response("INCOMING_FRIEND_REQUEST", requestId);
                    }
                }
            }

            try (PreparedStatement ps = con.prepareStatement(insertQuery)) {
                ps.setInt(1, loggedInUserId);
                ps.setInt(2, receiverId);
                ps.executeUpdate();
            }

            saveNotification(con, loggedInUserId, receiverId, "friend_request");
            return new Response("FRIEND_REQUEST_SENT", receiverId);

        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("SEND_FRIEND_REQUEST_FAILED", null);
        }
    }

    public Response getFriends(int loggedInUserId) {

        if (loggedInUserId <= 0) {
            return new Response("INVALID_USER", null);
        }

        String query
                = "SELECT U.USER_ID, U.USERNAME FROM USERS U "
                + "JOIN FRIENDSHIPS F ON (F.USER1_ID = U.USER_ID AND F.USER2_ID = ?) "
                + "OR (F.USER2_ID = U.USER_ID AND F.USER1_ID = ?) "
                + "ORDER BY U.USERNAME";

        ArrayList<FriendUser> friends = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, loggedInUserId);
            ps.setInt(2, loggedInUserId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    friends.add(readUser(con, rs));
                }
            }

            return new Response("GET_FRIENDS_SUCCESS", friends);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("GET_FRIENDS_FAILED", null);
        }
    }

    public Response getReceivedRequests(int loggedInUserId) {
        return getPendingRequests(loggedInUserId, true);
    }

    public Response getSentRequests(int loggedInUserId) {
        return getPendingRequests(loggedInUserId, false);
    }

    private Response getPendingRequests(int loggedInUserId, boolean received) {

        if (loggedInUserId <= 0) {
            return new Response("INVALID_USER", null);
        }

        String query
                = "SELECT R.REQUEST_ID, U.USER_ID, U.USERNAME, R.CREATED_AT "
                + "FROM FRIENDREQUESTS R JOIN USERS U ON ";

        if (received) {
            query += "R.SENDER_ID = U.USER_ID WHERE R.RECEIVER_ID = ? ";
        } else {
            query += "R.RECEIVER_ID = U.USER_ID WHERE R.SENDER_ID = ? ";
        }

        query += "AND R.STATUS = 'pending' ORDER BY R.REQUEST_ID DESC";

        ArrayList<HashMap<String, Object>> requests = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, loggedInUserId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HashMap<String, Object> request = new HashMap<>();
                    request.put("requestId", rs.getInt("REQUEST_ID"));
                    int userId = rs.getInt("USER_ID");
                    request.put("userId", userId);
                    request.put("picture", ProfileServices.loadPicture(con, userId));
                    request.put("username", rs.getString("USERNAME"));
                    request.put("createdAt", rs.getTimestamp("CREATED_AT"));
                    requests.add(request);
                }
            }

            return new Response("GET_REQUESTS_SUCCESS", requests);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("GET_REQUESTS_FAILED", null);
        }
    }

    public synchronized Response acceptFriendRequest(int loggedInUserId, int requestId) {
        return respondToRequest(loggedInUserId, requestId, "accepted");
    }

    public synchronized Response declineFriendRequest(int loggedInUserId, int requestId) {
        return respondToRequest(loggedInUserId, requestId, "declined");
    }

    public synchronized Response cancelFriendRequest(int loggedInUserId, int requestId) {
        return respondToRequest(loggedInUserId, requestId, "cancel");
    }

    private Response respondToRequest(int loggedInUserId, int requestId, String action) {

        if (loggedInUserId <= 0 || requestId <= 0) {
            return new Response("INVALID_FRIEND_REQUEST", null);
        }

        String query
                = "SELECT SENDER_ID, RECEIVER_ID FROM FRIENDREQUESTS "
                + "WHERE REQUEST_ID = ? AND STATUS = 'pending'";

        try (Connection con = DatabaseConnection.getConnection()) {

            int senderId;
            int receiverId;

            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setInt(1, requestId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new Response("REQUEST_UNAVAILABLE", null);
                    }
                    senderId = rs.getInt("SENDER_ID");
                    receiverId = rs.getInt("RECEIVER_ID");
                }
            }

            boolean cancel = action.equals("cancel");
            int ownerId = cancel ? senderId : receiverId;

            if (loggedInUserId != ownerId || senderId == receiverId) {
                return new Response("REQUEST_UNAVAILABLE", null);
            }

            if (action.equals("accepted")) {
                if (!acceptRequest(con, requestId, senderId, receiverId)) {
                    return new Response("REQUEST_UNAVAILABLE", null);
                }
            } else {
                String changeQuery;
                if (cancel) {
                    changeQuery = "DELETE FROM FRIENDREQUESTS WHERE REQUEST_ID = ? "
                            + "AND SENDER_ID = ? AND STATUS = 'pending'";
                } else {
                    changeQuery = "UPDATE FRIENDREQUESTS SET STATUS = 'declined', "
                            + "RESPONDED_AT = CURRENT_TIMESTAMP WHERE REQUEST_ID = ? "
                            + "AND RECEIVER_ID = ? AND STATUS = 'pending'";
                }

                try (PreparedStatement ps = con.prepareStatement(changeQuery)) {
                    ps.setInt(1, requestId);
                    ps.setInt(2, loggedInUserId);

                    if (ps.executeUpdate() != 1) {
                        return new Response("REQUEST_UNAVAILABLE", null);
                    }
                }
            }

            deleteRequestNotification(con, senderId, receiverId);

            if (cancel) {
                return new Response("FRIEND_REQUEST_CANCELLED", receiverId);
            }
            if (action.equals("declined")) {
                return new Response("FRIEND_REQUEST_DECLINED", senderId);
            }

            saveNotification(con, receiverId, senderId, "friend_request_accepted");
            return new Response("FRIEND_REQUEST_ACCEPTED", senderId);

        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("FRIEND_REQUEST_UPDATE_FAILED", null);
        }
    }

    private boolean acceptRequest(Connection con, int requestId,
            int senderId, int receiverId) throws SQLException {

        String updateQuery
                = "UPDATE FRIENDREQUESTS SET STATUS = 'accepted', "
                + "RESPONDED_AT = CURRENT_TIMESTAMP WHERE REQUEST_ID = ? "
                + "AND SENDER_ID = ? AND RECEIVER_ID = ? AND STATUS = 'pending'";

        String insertQuery
                = "INSERT INTO FRIENDSHIPS (USER1_ID, USER2_ID) VALUES (?, ?)";

        con.setAutoCommit(false);

        try {
            try (PreparedStatement ps = con.prepareStatement(updateQuery)) {
                ps.setInt(1, requestId);
                ps.setInt(2, senderId);
                ps.setInt(3, receiverId);

                if (ps.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
            }

            try (PreparedStatement ps = con.prepareStatement(insertQuery)) {
                ps.setInt(1, Math.min(senderId, receiverId));
                ps.setInt(2, Math.max(senderId, receiverId));

                if (ps.executeUpdate() != 1) {
                    con.rollback();
                    return false;
                }
            }

            con.commit();
        } catch (SQLException ex) {
            con.rollback();
            throw ex;
        }

        con.setAutoCommit(true);
        return true;
    }

    public synchronized Response removeFriend(int loggedInUserId, int friendId) {

        if (loggedInUserId <= 0 || friendId <= 0 || loggedInUserId == friendId) {
            return new Response("INVALID_FRIEND", null);
        }

        String findChat
                = "SELECT C.CHAT_ID "
                + "FROM CHATROOMS C "
                + "JOIN CHATPARTICIPANTS CP1 ON C.CHAT_ID = CP1.CHAT_ID "
                + "JOIN CHATPARTICIPANTS CP2 ON C.CHAT_ID = CP2.CHAT_ID "
                + "WHERE C.TYPE = 'private' "
                + "AND CP1.USER_ID = ? "
                + "AND CP2.USER_ID = ?";

        String deleteMessages
                = "DELETE FROM CHAtMESSAGES WHERE CHAT_ID = ?";

        String deleteParticipants
                = "DELETE FROM CHATPARTICIPANTS WHERE CHAT_ID = ?";

        String deleteChatroom
                = "DELETE FROM CHATROOMS WHERE CHAT_ID = ?";

        String query
                = "DELETE FROM FRIENDSHIPS WHERE (USER1_ID = ? AND USER2_ID = ?) "
                + "OR (USER1_ID = ? AND USER2_ID = ?)";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {

                List<Integer> chatIds = new ArrayList<>();

                // Find their private conversations.
                try (PreparedStatement ps = con.prepareStatement(findChat)) {

                    ps.setInt(1, loggedInUserId);
                    ps.setInt(2, friendId);

                    try (ResultSet rs = ps.executeQuery()) {

                        while (rs.next()) {
                            chatIds.add(rs.getInt("CHAT_ID"));
                        }
                    }
                }

                // Delete their private conversations.
                for (int chatId : chatIds) {

                    // Delete messages first.
                    try (PreparedStatement ps = con.prepareStatement(deleteMessages)) {
                        ps.setInt(1, chatId);
                        ps.executeUpdate();
                    }

                    // Delete participants.
                    try (PreparedStatement ps = con.prepareStatement(deleteParticipants)) {
                        ps.setInt(1, chatId);
                        ps.executeUpdate();
                    }

                    // Delete the chatroom.
                    try (PreparedStatement ps = con.prepareStatement(deleteChatroom)) {
                        ps.setInt(1, chatId);
                        ps.executeUpdate();
                    }
                }

                // Finally, delete the friendship.
                try (PreparedStatement ps = con.prepareStatement(query)) {

                    ps.setInt(1, loggedInUserId);
                    ps.setInt(2, friendId);
                    ps.setInt(3, friendId);
                    ps.setInt(4, loggedInUserId);

                    if (ps.executeUpdate() == 0) {
                        con.rollback();
                        return new Response("NOT_FRIENDS", null);
                    }
                }

                con.commit();

                return new Response("FRIEND_REMOVED", friendId);

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("REMOVE_FRIEND_FAILED", null);
        }
    }

    private void saveNotification(Connection con, int actorId, int userId, String type) {

        String userQuery = "SELECT USERNAME FROM USERS WHERE USER_ID = ?";
        String insertQuery
                = "INSERT INTO NOTIFICATIONS (USER_ID, ACTOR_ID, TYPE, CONTENT) "
                + "VALUES (?, ?, ?, ?)";

        try (PreparedStatement ps = con.prepareStatement(userQuery)) {
            ps.setInt(1, actorId);
            String content;

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                content = rs.getString("USERNAME");
            }

            if (type.equals("friend_request")) {
                content += " sent you a friend request.";
            } else {
                content += " accepted your friend request.";
            }

            try (PreparedStatement insert = con.prepareStatement(insertQuery)) {
                insert.setInt(1, userId);
                insert.setInt(2, actorId);
                insert.setString(3, type);
                insert.setString(4, content);
                insert.executeUpdate();
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    private void deleteRequestNotification(Connection con, int senderId, int receiverId) {

        String query
                = "DELETE FROM NOTIFICATIONS WHERE USER_ID = ? "
                + "AND ACTOR_ID = ? AND TYPE = 'friend_request'";

        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, receiverId);
            ps.setInt(2, senderId);
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }

    public Response getFriendNotifications(int loggedInUserId) {

        if (loggedInUserId <= 0) {
            return new Response("INVALID_USER", null);
        }

        String query
                = "SELECT NOTIFICATION_ID, ACTOR_ID, TYPE, CONTENT, IS_READ, CREATED_AT, ITEM_ID "
                + "FROM NOTIFICATIONS WHERE USER_ID = ? "
                + "AND TYPE IN ('friend_request', 'friend_request_accepted', "
                + "'contribution_received', 'contribution_update', 'gift_completed') "
                + "ORDER BY NOTIFICATION_ID DESC";

        ArrayList<HashMap<String, Object>> notifications = new ArrayList<>();

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {

            ps.setInt(1, loggedInUserId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HashMap<String, Object> notification = new HashMap<>();
                    notification.put("notificationId", rs.getInt("NOTIFICATION_ID"));
                    notification.put("actorId", rs.getInt("ACTOR_ID"));
                    notification.put("type", rs.getString("TYPE"));
                    notification.put("content", rs.getString("CONTENT"));
                    notification.put("isRead", rs.getBoolean("IS_READ"));
                    notification.put("createdAt", rs.getTimestamp("CREATED_AT"));
                    notification.put("itemId", rs.getInt("ITEM_ID"));
                    notifications.add(notification);
                }
            }
            return new Response("GET_FRIEND_NOTIFICATIONS_SUCCESS", notifications);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("GET_FRIEND_NOTIFICATIONS_FAILED", null);
        }
    }

    private int countUnread(Connection con, int loggedInUserId) throws SQLException {

        String query
                = "SELECT COUNT(*) FROM NOTIFICATIONS WHERE USER_ID = ? AND IS_READ = 0 "
                + "AND TYPE IN ('friend_request', 'friend_request_accepted', "
                + "'contribution_received', 'contribution_update', 'gift_completed')";

        try (PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public Response getUnreadFriendCount(int loggedInUserId) {

        if (loggedInUserId <= 0) {
            return new Response("INVALID_USER", null);
        }

        try (Connection con = DatabaseConnection.getConnection()) {
            return new Response("UNREAD_FRIEND_COUNT", countUnread(con, loggedInUserId));
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("UNREAD_FRIEND_COUNT_FAILED", null);
        }
    }

    public synchronized Response markAllFriendNotificationsRead(int loggedInUserId) {

        if (loggedInUserId <= 0) {
            return new Response("INVALID_USER", null);
        }

        String query
                = "UPDATE NOTIFICATIONS SET IS_READ = 1 WHERE USER_ID = ? AND IS_READ = 0 "
                + "AND TYPE IN ('friend_request', 'friend_request_accepted', "
                + "'contribution_received', 'contribution_update', 'gift_completed')";

        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement ps = con.prepareStatement(query)) {
            ps.setInt(1, loggedInUserId);
            ps.executeUpdate();
            return new Response("FRIEND_NOTIFICATIONS_READ", countUnread(con, loggedInUserId));
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("MARK_FRIEND_NOTIFICATIONS_FAILED", null);
        }
    }

    public synchronized Response openFriendNotification(int loggedInUserId, int notificationId) {

        if (loggedInUserId <= 0 || notificationId <= 0) {
            return new Response("NOTIFICATION_UNAVAILABLE", null);
        }

        String query
                = "SELECT TYPE FROM NOTIFICATIONS WHERE NOTIFICATION_ID = ? AND USER_ID = ? "
                + "AND TYPE IN ('friend_request', 'friend_request_accepted')";

        String deleteQuery
                = "DELETE FROM NOTIFICATIONS WHERE NOTIFICATION_ID = ? AND USER_ID = ? AND TYPE = ?";

        try (Connection con = DatabaseConnection.getConnection()) {
            String type;

            try (PreparedStatement ps = con.prepareStatement(query)) {
                ps.setInt(1, notificationId);
                ps.setInt(2, loggedInUserId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new Response("NOTIFICATION_UNAVAILABLE", null);
                    }
                    type = rs.getString("TYPE");
                }
            }

            try (PreparedStatement ps = con.prepareStatement(deleteQuery)) {
                ps.setInt(1, notificationId);
                ps.setInt(2, loggedInUserId);
                ps.setString(3, type);

                if (ps.executeUpdate() != 1) {
                    return new Response("NOTIFICATION_UNAVAILABLE", null);
                }
            }

            int unread = countUnread(con, loggedInUserId);
            if (type.equals("friend_request")) {
                return new Response("OPEN_FRIEND_REQUESTS", unread);
            }
            return new Response("OPEN_MY_FRIENDS", unread);

        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("OPEN_FRIEND_NOTIFICATION_FAILED", null);
        }
    }
}
