package sharedClasses;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

public class Contribution implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String giftName;
    private final String recipientName;
    private final BigDecimal amount;
    private final Date date;

    public Contribution(String giftName, String recipientName, BigDecimal amount, Date date) {
        this.giftName = giftName;
        this.recipientName = recipientName;
        this.amount = amount;
        this.date = date;
    }

    public String getGiftName() { return giftName; }
    public String getRecipientName() { return recipientName; }
    public BigDecimal getAmount() { return amount; }
    public Date getDate() { return date; }
}
