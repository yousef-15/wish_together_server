package ServerClasses;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import sharedClasses.Response;

/** Notifications about contributions: creating them and opening them. */
public class GiftNotifications {

    private static final String GIFT_QUERY =
            "SELECT W.USER_ID, U.USERNAME, P.NAME, P.PRICE FROM WISHLISTITEMS I "
            + "JOIN WISHLISTS W ON W.WISHLIST_ID = I.WISHLIST_ID "
            + "JOIN USERS U ON U.USER_ID = W.USER_ID "
            + "JOIN PRODUCTS P ON P.PRODUCT_ID = I.PRODUCT_ID "
            + "WHERE I.ITEM_ID = ?";

    /** Call inside the contribution transaction, after the insert. */
    static void send(Connection con, int buyerId, int itemId, BigDecimal remaining)
            throws SQLException {
        int ownerId;
        String gift;
        BigDecimal price;
        try (PreparedStatement ps = con.prepareStatement(GIFT_QUERY)) {
            ps.setInt(1, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
                ownerId = rs.getInt("USER_ID");
                gift = rs.getString("NAME");
                price = rs.getBigDecimal("PRICE");
            }
        }
        if (gift.length() > 100) {
            gift = gift.substring(0, 97) + "...";
        }

        boolean completed = remaining.signum() <= 0;
        // Rounded up, so an unfinished gift never says 0% left
        int left = completed ? 0 : remaining.multiply(BigDecimal.valueOf(100))
                .divide(price, 0, RoundingMode.UP).intValue();

        if (completed) {
            insert(con, ownerId, buyerId, itemId, "gift_completed",
                    "Congratulations! You received your wish: '" + gift + "'.");
        } else {
            insert(con, ownerId, buyerId, itemId, "contribution_received",
                    "You received a contribution on '" + gift + "' and there is "
                    + left + "% left to have the gift.");
        }

        String message = completed
                ? "'" + gift + "' is now fully funded, so the owner receives the gift."
                : "Someone else contributed to '" + gift + "'. There is " + left
                + "% left for the owner to receive the gift.";

        // Earlier contributors who are still friends with the owner
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT DISTINCT K.BUYER_ID FROM CONTRIBUTIONS K "
                + "WHERE K.ITEM_ID = ? AND K.BUYER_ID <> ? AND EXISTS "
                + "(SELECT 1 FROM FRIENDSHIPS F WHERE "
                + "(F.USER1_ID = K.BUYER_ID AND F.USER2_ID = ?) OR "
                + "(F.USER2_ID = K.BUYER_ID AND F.USER1_ID = ?))")) {
            ps.setInt(1, itemId);
            ps.setInt(2, buyerId);
            ps.setInt(3, ownerId);
            ps.setInt(4, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    insert(con, rs.getInt(1), buyerId, itemId,
                            "contribution_update", message);
                }
            }
        }
    }

    private static void insert(Connection con, int userId, int actorId, int itemId,
            String type, String content) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO NOTIFICATIONS (USER_ID, ACTOR_ID, TYPE, CONTENT, ITEM_ID) "
                + "VALUES (?, ?, ?, ?, ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, actorId);
            ps.setString(3, type);
            ps.setString(4, content);
            ps.setInt(5, itemId);
            ps.executeUpdate();
        }
    }

    /** Marks the notification read and returns what the client needs to navigate. */
    public Response open(int userId, int notificationId) {
        try (Connection con = DatabaseConnection.getConnection()) {
            HashMap<String, Object> data = new HashMap<>();
            int itemId;
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT TYPE, ITEM_ID FROM NOTIFICATIONS "
                    + "WHERE NOTIFICATION_ID = ? AND USER_ID = ? AND ITEM_ID IS NOT NULL")) {
                ps.setInt(1, notificationId);
                ps.setInt(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new Response("NOTIFICATION_UNAVAILABLE", null);
                    }
                    data.put("type", rs.getString("TYPE"));
                    itemId = rs.getInt("ITEM_ID");
                }
            }
            try (PreparedStatement ps = con.prepareStatement(GIFT_QUERY)) {
                ps.setInt(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return new Response("NOTIFICATION_UNAVAILABLE", null);
                    }
                    data.put("itemId", itemId);
                    data.put("ownerId", rs.getInt("USER_ID"));
                    data.put("ownerName", rs.getString("USERNAME"));
                    data.put("giftName", rs.getString("NAME"));
                }
            }
            ArrayList<String> contributors = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT DISTINCT U.USERNAME FROM CONTRIBUTIONS K "
                    + "JOIN USERS U ON U.USER_ID = K.BUYER_ID WHERE K.ITEM_ID = ?")) {
                ps.setInt(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        contributors.add(rs.getString(1));
                    }
                }
            }
            data.put("contributors", contributors);

            // Kept in the list, so the celebration can be watched again
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE NOTIFICATIONS SET IS_READ = 1 WHERE NOTIFICATION_ID = ?")) {
                ps.setInt(1, notificationId);
                ps.executeUpdate();
            }
            return new Response("OPEN_GIFT_NOTIFICATION", data);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("OPEN_GIFT_NOTIFICATION_FAILED", null);
        }
    }
}
