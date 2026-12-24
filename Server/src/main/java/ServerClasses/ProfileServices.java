package ServerClasses;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import sharedClasses.Contribution;
import sharedClasses.Response;
import sharedClasses.UserProfile;

public class ProfileServices {

    private static final String USER_QUERY =
            "SELECT USERNAME, EMAIL FROM USERS WHERE USER_ID = ?";

    private static final String HISTORY_QUERY =
            "SELECT P.name AS GIFT_NAME, U.username, C.amount, C.contributed_at "
            + "FROM Contributions C "
            + "JOIN WishListItems I ON I.item_id = C.item_id "
            + "JOIN WishLists W ON W.wishlist_id = I.wishlist_id "
            + "JOIN Users U ON U.user_id = W.user_id "
            + "JOIN Products P ON P.product_id = I.product_id "
            + "WHERE C.buyer_id = ? "
            + "ORDER BY C.contributed_at DESC";

    // contributed_at is allowed to be NULL in the database
    private static Date toDate(Timestamp time) {
        return time == null ? null : new Date(time.getTime());
    }

    private static final int MAX_BYTES = 5 * 1024 * 1024;

    // Saves the file on the server and stores its path in Users.profile_picture
    public Response savePicture(int userId, byte[] data) {
        String type = imageType(data);
        if (type == null || data.length > MAX_BYTES) {
            return new Response("PICTURE_INVALID", null);
        }
        Path file = Paths.get("uploads", "user_" + userId + "." + type);

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE USERS SET PROFILE_PICTURE = ? WHERE USER_ID = ?")) {
            Files.createDirectories(file.getParent());
            Files.write(file, data);
            ps.setString(1, file.toString());
            ps.setInt(2, userId);
            ps.executeUpdate();
            return new Response("PICTURE_SAVED", null);
        } catch (SQLException | IOException ex) {
            ex.printStackTrace();
            return new Response("PICTURE_FAILED", null);
        }
    }

    // Checks the first bytes, so the file name is never trusted
    private static String imageType(byte[] d) {
        if (d == null || d.length < 4) {
            return null;
        }
        if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') {
            return "png";
        }
        return (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 ? "jpg" : null;
    }

    // Separate query: a picture problem must not stop the whole profile
    private static byte[] loadPicture(Connection con, int userId) {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT PROFILE_PICTURE FROM USERS WHERE USER_ID = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readPicture(rs.getString(1)) : null;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            return null;
        }
    }

    private static byte[] readPicture(String path) {
        if (path == null) {
            return null;
        }
        try {
            return Files.readAllBytes(Paths.get(path));
        } catch (IOException | InvalidPathException ex) {
            return null;
        }
    }

    public Response getProfile(int userId) {

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement userPs = con.prepareStatement(USER_QUERY);
             PreparedStatement historyPs = con.prepareStatement(HISTORY_QUERY)) {

            userPs.setInt(1, userId);
            historyPs.setInt(1, userId);

            try (ResultSet user = userPs.executeQuery()) {

                if (!user.next()) {
                    return new Response("PROFILE_NOT_FOUND", null);
                }

                String username = user.getString("USERNAME");
                String email = user.getString("EMAIL");
                byte[] picture = loadPicture(con, userId);

                List<Contribution> history = new ArrayList<>();

                try (ResultSet rs = historyPs.executeQuery()) {
                    while (rs.next()) {
                        history.add(new Contribution(
                                rs.getString("GIFT_NAME"),
                                rs.getString("USERNAME"),
                                rs.getBigDecimal("AMOUNT"),
                                toDate(rs.getTimestamp("CONTRIBUTED_AT"))
                        ));
                    }
                }

                return new Response("PROFILE_SUCCESS",
                        new UserProfile(username, email, picture, history));
            }

        } catch (SQLException ex) {
            ex.printStackTrace();
            return new Response("PROFILE_FAILED", ex.getMessage());
        }
    }
}
