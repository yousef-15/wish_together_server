package sharedClasses;

public class FriendUser extends User {

    private static final long serialVersionUID = 1L;

    private final byte[] picture;

    public FriendUser(int userId, String username, byte[] picture) {
        super(userId, username, null, null);
        this.picture = picture;
    }

    public byte[] getPicture() {
        return picture;
    }
}
