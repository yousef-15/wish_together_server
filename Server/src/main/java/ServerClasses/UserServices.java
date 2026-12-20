/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ServerClasses;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import sharedClasses.Response;
import sharedClasses.User;

/**
 *
 * @author HP
 */
public class UserServices {
    public Response register(User user) {

        String checkQuery =
                "SELECT USERNAME, EMAIL FROM USERS "
                + "WHERE USERNAME = ? OR EMAIL = ?";

        String insertQuery =
                "INSERT INTO USERS "
                + "(USERNAME, EMAIL, PASSWORD_HASH) "
                + "VALUES (?, ?, ?)";

        try (Connection con =
                     DatabaseConnection.getConnection()) {
            
            try (PreparedStatement ps =
                    con.prepareStatement(checkQuery)) {

                ps.setString(1, user.getUsername());
                ps.setString(2, user.getEmail());

                try (ResultSet rs = ps.executeQuery()) {

                    while (rs.next()) {

                        if (rs.getString("USERNAME")
                                .equalsIgnoreCase(user.getUsername())) {
                            return new Response("USERNAME_EXISTS",null);
                        }

                        if (rs.getString("EMAIL")
                                .equalsIgnoreCase(user.getEmail())) {
                            return new Response("EMAIL_EXISTS",null);
                        }
                    }
                }
            }

            
            try (PreparedStatement ps =
                    con.prepareStatement(insertQuery)) {

                ps.setString(1, user.getUsername());
                ps.setString(2, user.getEmail());
                ps.setString(3, user.getPassword());

                ps.executeUpdate();
            }
            try(PreparedStatement ps = con.prepareStatement("VALUES IDENTITY_VAL_LOCAL()")){
                ResultSet res = ps.executeQuery();
                if (res.next()) {

                    int generatedId = res.getInt(1);

                    // Create a safe User object without password
                    User registeredUser = new User(
                            generatedId,
                            user.getUsername(),
                            user.getEmail(),
                            null
                    );

                    return new Response(
                            "REGISTER_SUCCESS",
                            registeredUser
                    );
                }
            }

        } catch (SQLException ex) {

            ex.printStackTrace();

            if ("23505".equals(ex.getSQLState())) {
                return new Response("USER_ALREADY_EXISTS", null);
            }

            return new Response("REGISTER_FAILED", null);
        }

        return new Response("REGISTER_FAILED", null);
    }
    
    public Response login(User user) {

        String query =
            "SELECT USER_ID, USERNAME, EMAIL, PASSWORD_HASH "
            + "FROM USERS WHERE EMAIL = ? AND PASSWORD_HASH = ?";

        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            ps.setString(1, user.getEmail());
            ps.setString(2, user.getPassword());

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    User loggedInUser = new User(
                            rs.getInt("USER_ID"),
                            rs.getString("USERNAME"),
                            rs.getString("EMAIL"),
                            null
                    );

                    return new Response("LOGIN_SUCCESS", loggedInUser);
                }

                return new Response("INVALID_CREDENTIALS", null);
            }

        } catch (SQLException ex) {

            ex.printStackTrace();
            return new Response("LOGIN_FAILED", null);
        }
    }
}
