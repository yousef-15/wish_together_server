/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package sharedClasses;

import java.io.Serializable;

public class WishlistItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private final int itemId;
    private final Product product;
    private final String status;

    public WishlistItem(int itemId, Product product, String status) {
        this.itemId = itemId;
        this.product = product;
        this.status = status;
    }

    public int getItemId() { return itemId; }
    public Product getProduct() { return product; }
    public String getStatus() { return status; }
}