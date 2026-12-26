
package sharedClasses;

import java.io.Serializable;

public class ConversationInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    private int chatId;
    private int friendId;
    private String friendName;
    private String profilePicture;
    private boolean online;

    public ConversationInfo(
            int chatId,
            int friendId,
            String friendName,
            String profilePicture,
            boolean online) {

        this.chatId = chatId;
        this.friendId = friendId;
        this.friendName = friendName;
        this.profilePicture = profilePicture;
        this.online = online;
    }

    public int getChatId() {
        return chatId;
    }

    public int getFriendId() {
        return friendId;
    }

    public String getFriendName() {
        return friendName;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public boolean isOnline() {
        return online;
    }
}
