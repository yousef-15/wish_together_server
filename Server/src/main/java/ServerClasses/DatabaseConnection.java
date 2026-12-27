package ServerClasses;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String URL = "jdbc:derby:wishTogether;create=true";

    private static boolean ready = false;

    public static Connection getConnection() throws SQLException {
        createTablesIfMissing();
        return open();
    }

    private static Connection open() throws SQLException {
        return DriverManager.getConnection(URL, "root", "root");
    }

    private static synchronized void createTablesIfMissing() throws SQLException {
        if (ready) {
            return;
        }

        try (Connection con = open()) {
            try (ResultSet tables = con.getMetaData().getTables(
                    null, "ROOT", "USERS", null)) {
                if (tables.next()) {
                    ready = true;
                    return;
                }
            }

            // All or nothing: a failure must not leave half of the tables
            con.setAutoCommit(false);
            try (Statement statement = con.createStatement()) {
                for (String sql : SETUP) {
                    statement.execute(sql);
                }
                con.commit();
                ready = true;
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private static final String[] SETUP = {
        "CREATE TABLE Users ( user_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, username VARCHAR(50) NOT NULL UNIQUE, email VARCHAR(255) NOT NULL UNIQUE, password_hash VARCHAR(255) NOT NULL, profile_picture VARCHAR(500), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP )",
        "CREATE TABLE FriendRequests ( request_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, sender_id INT NOT NULL, receiver_id INT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'pending', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, responded_at TIMESTAMP, CHECK (status IN ('pending', 'accepted', 'declined')), FOREIGN KEY (sender_id) REFERENCES Users(user_id), FOREIGN KEY (receiver_id) REFERENCES Users(user_id) )",
        "CREATE TABLE Friendships ( friendship_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user1_id INT NOT NULL, user2_id INT NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, UNIQUE (user1_id, user2_id), FOREIGN KEY (user1_id) REFERENCES Users(user_id), FOREIGN KEY (user2_id) REFERENCES Users(user_id) )",
        "CREATE TABLE Categories ( category_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(100) NOT NULL UNIQUE, description VARCHAR(2000) )",
        "CREATE TABLE Products ( product_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, name VARCHAR(150) NOT NULL, description VARCHAR(2000), price DECIMAL(10,2) NOT NULL, image_url VARCHAR(500), category_id INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (category_id) REFERENCES Categories(category_id) )",
        "CREATE TABLE WishLists ( wishlist_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id INT NOT NULL UNIQUE, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP, FOREIGN KEY (user_id) REFERENCES Users(user_id) )",
        "CREATE TABLE WishListItems ( item_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, wishlist_id INT NOT NULL, product_id INT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'available', added_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, CHECK (status IN ('available', 'fully_funded', 'purchased')), FOREIGN KEY (wishlist_id) REFERENCES WishLists(wishlist_id), FOREIGN KEY (product_id) REFERENCES Products(product_id) )",
        "CREATE TABLE Contributions ( contribution_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, item_id INT NOT NULL, buyer_id INT NOT NULL, amount DECIMAL(10,2) NOT NULL, contributed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, completed_at TIMESTAMP, FOREIGN KEY (item_id) REFERENCES WishListItems(item_id), FOREIGN KEY (buyer_id) REFERENCES Users(user_id) )",
        "CREATE TABLE GiftPurchases ( purchase_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, item_id INT NOT NULL UNIQUE, video_url VARCHAR(500), purchased_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (item_id) REFERENCES WishListItems(item_id) )",
        "CREATE TABLE ChatRooms ( chat_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, type VARCHAR(30) NOT NULL, item_id INT, is_active SMALLINT NOT NULL DEFAULT 1, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, CHECK (type IN ('private', 'gift_coordination')), FOREIGN KEY (item_id) REFERENCES WishListItems(item_id) )",
        "CREATE TABLE ChatParticipants ( chat_id INT NOT NULL, user_id INT NOT NULL, joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (chat_id, user_id), FOREIGN KEY (chat_id) REFERENCES ChatRooms(chat_id), FOREIGN KEY (user_id) REFERENCES Users(user_id) )",
        "CREATE TABLE ChatMessages ( message_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, chat_id INT NOT NULL, sender_id INT NOT NULL, message_text VARCHAR(2000), sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (chat_id) REFERENCES ChatRooms(chat_id), FOREIGN KEY (sender_id) REFERENCES Users(user_id) )",
        "CREATE TABLE Notifications ( notification_id INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id INT NOT NULL, actor_id INT, type VARCHAR(40) NOT NULL, item_id INT, purchase_id INT, content VARCHAR(2000), is_read SMALLINT NOT NULL DEFAULT 0, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, CHECK (type IN ('friend_request', 'friend_request_accepted', 'gift_completed', 'contribution_received', 'contribution_update')), FOREIGN KEY (user_id) REFERENCES Users(user_id), FOREIGN KEY (actor_id) REFERENCES Users(user_id), FOREIGN KEY (item_id) REFERENCES WishListItems(item_id), FOREIGN KEY (purchase_id) REFERENCES GiftPurchases(purchase_id) )",
        "CREATE INDEX idx_friend_requests ON FriendRequests (sender_id, receiver_id, status)",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Electronics')",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Fashion')",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Home & Furniture')",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Sports & Fitness')",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Books & Education')",
        "INSERT INTO CATEGORIES (NAME) VALUES ('Beauty & Personal Care')"
    };
}