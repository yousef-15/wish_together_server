package sharedClasses;

import java.io.Serializable;

public class Product implements Serializable {

    private static final long serialVersionUID = 2L;

    private final int id;
    private final String name, description, imagePath;
    private final double price;
    private final int categoryId;
    private final String categoryName;
    private byte[] imageData;

    public Product(int id, String name, String description, double price,
                   String imagePath, int categoryId, String categoryName) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.imagePath = imagePath;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
    }

    public byte[] getImageData() { return imageData; }
    public void setImageData(byte[] imageData) { this.imageData = imageData; }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public double getPrice() { return price; }
    public String getImagePath() { return imagePath; }
    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
}