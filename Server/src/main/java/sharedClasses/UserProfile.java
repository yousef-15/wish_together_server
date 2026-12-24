package sharedClasses;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public class UserProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String username;
    private final String email;
    private final byte[] picture;
    private final List<Contribution> contributions;

    public UserProfile(String username, String email, byte[] picture,
            List<Contribution> contributions) {
        this.username = username;
        this.email = email;
        this.picture = picture;
        this.contributions = contributions;
    }

    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public byte[] getPicture() { return picture; }
    public List<Contribution> getContributions() { return contributions; }

    public BigDecimal getTotalGiven() {
        BigDecimal total = BigDecimal.ZERO;
        for (Contribution c : contributions) {
            total = total.add(c.getAmount());
        }
        return total;
    }
}