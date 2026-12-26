package ServerClasses;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class OnlineUsers {

    private static final ConcurrentHashMap<Integer, ClientHandler> onlineUsers
            = new ConcurrentHashMap<>();

    public static void addUser(int userId, ClientHandler handler) {
        onlineUsers.put(userId, handler);
    }

    public static void removeUser(int userId, ClientHandler handler) {
        onlineUsers.remove(userId, handler);
    }

    public static boolean isOnline(int userId) {
        return onlineUsers.containsKey(userId);
    }

    public static ClientHandler getUser(int userId) {
        return onlineUsers.get(userId);
    }

    public static Map<Integer, ClientHandler> getOnlineUsers() {
        return new ConcurrentHashMap<>(onlineUsers);
    }
}
