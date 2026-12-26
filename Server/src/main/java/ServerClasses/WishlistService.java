package ServerClasses;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import sharedClasses.Product;
import sharedClasses.WishlistItem;

public class WishlistService {

    private static final String MY_WISHLIST
            = "(SELECT W.WISHLIST_ID FROM WISHLISTS W "
            + "JOIN USERS U ON U.USER_ID = W.USER_ID WHERE U.EMAIL = ?)";

    public boolean addToWishlist(String email, int productId) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection()) {
            createWishlistIfMissing(con, email);

            try (PreparedStatement pst = con.prepareStatement(
                    "SELECT ITEM_ID FROM WISHLISTITEMS WHERE WISHLIST_ID = " + MY_WISHLIST
                    + " AND PRODUCT_ID = ?")) {
                pst.setString(1, email);
                pst.setInt(2, productId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        return false;
                    }
                }
            }

            try (PreparedStatement pst = con.prepareStatement(
                    "INSERT INTO WISHLISTITEMS (WISHLIST_ID, PRODUCT_ID) "
                    + "SELECT W.WISHLIST_ID, P.PRODUCT_ID FROM WISHLISTS W "
                    + "JOIN USERS U ON U.USER_ID = W.USER_ID "
                    + "JOIN PRODUCTS P ON P.PRODUCT_ID = ? "
                    + "WHERE U.EMAIL = ?")) {
                pst.setInt(1, productId);
                pst.setString(2, email);
                if (pst.executeUpdate() == 0) {
                    throw new SQLException("Product not found: " + productId);
                }
            }
            return true;
        }
    }

    public Vector<WishlistItem> getWishlist(String email) throws SQLException {
        String sql = "SELECT I.ITEM_ID, I.STATUS, P.PRODUCT_ID, P.NAME, P.DESCRIPTION, P.PRICE, "
                + "P.IMAGE_URL, P.CATEGORY_ID, C.NAME AS CATEGORY_NAME, "
                + "(SELECT COALESCE(SUM(K.AMOUNT), 0) FROM CONTRIBUTIONS K "
                + "WHERE K.ITEM_ID = I.ITEM_ID) AS TARGET_PRICE "
                + "FROM WISHLISTITEMS I "
                + "JOIN PRODUCTS P ON P.PRODUCT_ID = I.PRODUCT_ID "
                + "LEFT JOIN CATEGORIES C ON C.CATEGORY_ID = P.CATEGORY_ID "
                + "WHERE I.WISHLIST_ID = " + MY_WISHLIST
                + " ORDER BY I.ITEM_ID";
        Vector<WishlistItem> items = new Vector<>();
        try (Connection con = DatabaseConnection.getConnection(); PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, email);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    Product product = new Product(rs.getInt("PRODUCT_ID"), rs.getString("NAME"),
                            rs.getString("DESCRIPTION"), rs.getDouble("PRICE"),
                            rs.getString("IMAGE_URL"), rs.getInt("CATEGORY_ID"),
                            rs.getString("CATEGORY_NAME"));
                    product.setImageData(ImageStorage.load(product.getImagePath()));
                    items.add(new WishlistItem(rs.getInt("ITEM_ID"), product,
                            rs.getString("STATUS"), rs.getDouble("TARGET_PRICE")));
                }
            }
        }
        return items;
    }

    public boolean removeFromWishlist(String email, int itemId) throws SQLException {
        String sql = "DELETE FROM WISHLISTITEMS "
                + "WHERE ITEM_ID = ? "
                + "AND STATUS = 'available' "
                + "AND WISHLIST_ID = " + MY_WISHLIST
                + "AND NOT EXISTS ("
                + "SELECT 1 FROM CONTRIBUTIONS K "
                + "WHERE K.ITEM_ID = WISHLISTITEMS.ITEM_ID)";
        String findGiftChat
                = "SELECT CHAT_ID FROM CHATROOMS "
                + "WHERE TYPE = 'gift_coordination' AND ITEM_ID = ?";

        String deleteMessages
                = "DELETE FROM CHAtMESSAGES WHERE CHAT_ID = ?";

        String deleteParticipants
                = "DELETE FROM CHATPARTICIPANTS WHERE CHAT_ID = ?";

        String deleteChatroom
                = "DELETE FROM CHATROOMS WHERE CHAT_ID = ?";

        try (Connection con = DatabaseConnection.getConnection()) {

            con.setAutoCommit(false);

            try {

                // First, remove the wishlist item.
                try (PreparedStatement pst = con.prepareStatement(sql)) {

                    pst.setInt(1, itemId);
                    pst.setString(2, email);

                    if (pst.executeUpdate() == 0) {
                        con.rollback();
                        return false;
                    }
                }

                // Find the gift coordination chat for this product.
                List<Integer> chatIds = new ArrayList<>();

                try (PreparedStatement pst = con.prepareStatement(findGiftChat)) {

                    pst.setInt(1, itemId);

                    try (ResultSet rs = pst.executeQuery()) {
                        while (rs.next()) {
                            chatIds.add(rs.getInt("CHAT_ID"));
                        }
                    }
                }

                // Delete the associated gift chats.
                for (int chatId : chatIds) {

                    try (PreparedStatement pst = con.prepareStatement(deleteMessages)) {
                        pst.setInt(1, chatId);
                        pst.executeUpdate();
                    }

                    try (PreparedStatement pst = con.prepareStatement(deleteParticipants)) {
                        pst.setInt(1, chatId);
                        pst.executeUpdate();
                    }

                    try (PreparedStatement pst = con.prepareStatement(deleteChatroom)) {
                        pst.setInt(1, chatId);
                        pst.executeUpdate();
                    }
                }

                con.commit();
                return true;

            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private void createWishlistIfMissing(Connection con, String email) throws SQLException {
        String sql = "INSERT INTO WISHLISTS (USER_ID) SELECT USER_ID FROM USERS "
                + "WHERE EMAIL = ? AND USER_ID NOT IN (SELECT USER_ID FROM WISHLISTS)";
        try (PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, email);
            pst.executeUpdate();
        }
    }
}
