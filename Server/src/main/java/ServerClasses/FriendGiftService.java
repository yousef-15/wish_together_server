package ServerClasses;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Vector;
import sharedClasses.Product;
import sharedClasses.Response;
import sharedClasses.WishlistItem;

/**
 * Friend wishlists and contributions. Every query checks the friendship.
 */
public class FriendGiftService {

    // One friend may give at most this share of an item's price, in total
    private static final BigDecimal MAX_SHARE = new BigDecimal("0.25");

    // Parameters: logged-in user id (twice)
    private static final String FRIEND_ITEMS
            = "SELECT I.ITEM_ID, I.STATUS, W.USER_ID AS OWNER_ID, P.PRODUCT_ID, P.NAME, "
            + "P.DESCRIPTION, P.PRICE, P.IMAGE_URL, P.CATEGORY_ID, C.NAME AS CATEGORY_NAME, "
            + "(SELECT COALESCE(SUM(K.AMOUNT), 0) FROM CONTRIBUTIONS K "
            + "WHERE K.ITEM_ID = I.ITEM_ID) AS COLLECTED "
            + "FROM WISHLISTITEMS I "
            + "JOIN WISHLISTS W ON W.WISHLIST_ID = I.WISHLIST_ID "
            + "JOIN PRODUCTS P ON P.PRODUCT_ID = I.PRODUCT_ID "
            + "LEFT JOIN CATEGORIES C ON C.CATEGORY_ID = P.CATEGORY_ID "
            + "WHERE EXISTS (SELECT 1 FROM FRIENDSHIPS F "
            + "WHERE (F.USER1_ID = ? AND F.USER2_ID = W.USER_ID) "
            + "OR (F.USER2_ID = ? AND F.USER1_ID = W.USER_ID)) ";

    public Response getFriendWishlist(int userId, int friendId) {
        try (Connection con = DatabaseConnection.getConnection()) {
            if (!areFriends(con, userId, friendId)) {
                return new Response("NOT_FRIENDS", null);
            }
            Vector<WishlistItem> items = new Vector<>();
            try (PreparedStatement ps = con.prepareStatement(
                    FRIEND_ITEMS + "AND W.USER_ID = ? ORDER BY I.ITEM_ID")) {
                ps.setInt(1, userId);
                ps.setInt(2, userId);
                ps.setInt(3, friendId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        items.add(toItem(rs));
                    }
                }
            }
            HashMap<String, Object> data = new HashMap<>();
            data.put("items", items);
            data.put("picture", ProfileServices.loadPicture(con, friendId));
            return new Response("SUCCESS", data);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("DATABASE_ERROR", null);
        }
    }

    public Response getFriendGift(int userId, int itemId) {
        try (Connection con = DatabaseConnection.getConnection()) {
            WishlistItem item = findItem(con, userId, itemId);
            if (item == null) {
                return new Response("GIFT_UNAVAILABLE", null);
            }
            ArrayList<HashMap<String, Object>> contributors = new ArrayList<>();
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT U.USER_ID, U.USERNAME, SUM(K.AMOUNT) AS TOTAL "
                    + "FROM CONTRIBUTIONS K JOIN USERS U ON U.USER_ID = K.BUYER_ID "
                    + "WHERE K.ITEM_ID = ? GROUP BY U.USER_ID, U.USERNAME "
                    + "ORDER BY TOTAL DESC")) {
                ps.setInt(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        HashMap<String, Object> row = new HashMap<>();
                        row.put("username", rs.getString("USERNAME"));
                        row.put("amount", rs.getBigDecimal("TOTAL"));
                        row.put("picture", ProfileServices.loadPicture(con, rs.getInt("USER_ID")));
                        contributors.add(row);
                    }
                }
            }
            HashMap<String, Object> data = new HashMap<>();
            data.put("item", item);
            data.put("allowance", allowance(con, userId, item));
            data.put("contributors", contributors);
            return new Response("SUCCESS", data);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("DATABASE_ERROR", null);
        }
    }

    // static synchronized: two clients must not fill the same remaining amount
    public static synchronized Response contribute(int userId, int itemId, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            return new Response("INVALID_AMOUNT", null);
        }
        try (Connection con = DatabaseConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Response response = addContribution(con, userId, itemId, amount);
                if ("SUCCESS".equals(response.getStatus())) {
                    con.commit();
                } else {
                    con.rollback();
                }
                return response;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("DATABASE_ERROR", null);
        }
    }

    private static Response addContribution(Connection con, int userId, int itemId,
            BigDecimal amount) throws SQLException {
        WishlistItem item = findItem(con, userId, itemId);
        if (item == null || "purchased".equals(item.getStatus())) {
            return new Response("GIFT_UNAVAILABLE", null);
        }
        BigDecimal remaining = remaining(item);
        if (amount.compareTo(allowance(con, userId, item)) > 0) {
            return new Response("AMOUNT_TOO_HIGH", null);
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO CONTRIBUTIONS (ITEM_ID, BUYER_ID, AMOUNT, CONTRIBUTED_AT) "
                + "VALUES (?, ?, ?, CURRENT_TIMESTAMP)")) {
            ps.setInt(1, itemId);
            ps.setInt(2, userId);
            ps.setBigDecimal(3, amount);
            ps.executeUpdate();
        }
        if (amount.compareTo(remaining) == 0) {
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE WISHLISTITEMS SET STATUS = 'fully_funded' WHERE ITEM_ID = ?")) {
                ps.setInt(1, itemId);
                ps.executeUpdate();
            }
        }
        GiftNotifications.send(con, userId, itemId, remaining.subtract(amount));
        // Get the wishlist owner.
        int ownerId;

        try (PreparedStatement ps = con.prepareStatement(
                "SELECT W.USER_ID FROM WISHLISTITEMS I "
                + "JOIN WISHLISTS W ON W.WISHLIST_ID = I.WISHLIST_ID "
                + "WHERE I.ITEM_ID = ?")) {

            ps.setInt(1, itemId);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Wishlist owner not found.");
                }

                ownerId = rs.getInt("USER_ID");
            }
        }

        // Find or create the secret group and add its contributors.
        ChatService chatService = new ChatService();

        int chatId = chatService.getOrCreateGiftChat(con, itemId, ownerId);

        return new Response("SUCCESS", chatId);
    }

    private static BigDecimal remaining(WishlistItem item) {
        return BigDecimal.valueOf(item.getProduct().getPrice())
                .subtract(BigDecimal.valueOf(item.getTargetPrice()))
                .max(BigDecimal.ZERO);
    }

    /**
     * How much this user may still give: the smaller of their limit and what is
     * left.
     */
    private static BigDecimal allowance(Connection con, int userId, WishlistItem item)
            throws SQLException {
        if ("purchased".equals(item.getStatus())) {
            return BigDecimal.ZERO;
        }
        // Rounded up to a cent, so four friends can always complete a gift
        BigDecimal limit = BigDecimal.valueOf(item.getProduct().getPrice())
                .multiply(MAX_SHARE).setScale(2, RoundingMode.UP);
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COALESCE(SUM(AMOUNT), 0) FROM CONTRIBUTIONS "
                + "WHERE ITEM_ID = ? AND BUYER_ID = ?")) {
            ps.setInt(1, item.getItemId());
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return limit.subtract(rs.getBigDecimal(1))
                        .min(remaining(item)).max(BigDecimal.ZERO);
            }
        }
    }

    private static boolean areFriends(Connection con, int userId, int friendId)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM FRIENDSHIPS WHERE (USER1_ID = ? AND USER2_ID = ?) "
                + "OR (USER1_ID = ? AND USER2_ID = ?)")) {
            ps.setInt(1, userId);
            ps.setInt(2, friendId);
            ps.setInt(3, friendId);
            ps.setInt(4, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static WishlistItem findItem(Connection con, int userId, int itemId)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(FRIEND_ITEMS + "AND I.ITEM_ID = ?")) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, itemId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toItem(rs) : null;
            }
        }
    }

    private static WishlistItem toItem(ResultSet rs) throws SQLException {
        Product product = new Product(rs.getInt("PRODUCT_ID"), rs.getString("NAME"),
                rs.getString("DESCRIPTION"), rs.getDouble("PRICE"),
                rs.getString("IMAGE_URL"), rs.getInt("CATEGORY_ID"),
                rs.getString("CATEGORY_NAME"));
        product.setImageData(ImageStorage.load(product.getImagePath()));
        // targetPrice holds the amount collected so far, as in WishlistService
        return new WishlistItem(rs.getInt("ITEM_ID"), product,
                rs.getString("STATUS"), rs.getDouble("COLLECTED"));
    }
}
