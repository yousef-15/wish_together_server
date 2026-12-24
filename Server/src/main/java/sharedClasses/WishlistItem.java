package sharedClasses;

import java.io.Serializable;

public class WishlistItem implements Serializable {

    private static final long serialVersionUID = 2L;

    private final int itemId;
    private final Product product;
    private final String status;
    private final double targetPrice;

    public WishlistItem(int itemId, Product product, String status, double targetPrice) {
        this.itemId = itemId;
        this.product = product;
        this.status = status;
        this.targetPrice = targetPrice;
    }

    public int getItemId() { return itemId; }
    public Product getProduct() { return product; }
    public String getStatus() { return status; }
    public double getTargetPrice() { return targetPrice; }
}