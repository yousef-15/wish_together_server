/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ServerClasses;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Vector;
import sharedClasses.Category;
import sharedClasses.Product;

public class ProductService {

    // fills the ComboBox: category id + name
    public Vector<Category> getCategories() throws SQLException {
        Vector<Category> categories = new Vector<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(
                     "SELECT CATEGORY_ID, NAME FROM CATEGORIES ORDER BY CATEGORY_ID");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                categories.add(new Category(rs.getInt("CATEGORY_ID"), rs.getString("NAME")));
            }
        }
        return categories;
    }

    public Vector<Product> getProducts() throws SQLException {
        String sql = "SELECT P.PRODUCT_ID, P.NAME, P.DESCRIPTION, P.PRICE, P.IMAGE_URL, "
                + "P.CATEGORY_ID, C.NAME AS CATEGORY_NAME "
                + "FROM PRODUCTS P JOIN CATEGORIES C ON P.CATEGORY_ID = C.CATEGORY_ID "
                + "ORDER BY P.PRODUCT_ID";
        Vector<Product> products = new Vector<>();
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql);
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                products.add(new Product(rs.getInt("PRODUCT_ID"), rs.getString("NAME"),
                        rs.getString("DESCRIPTION"), rs.getDouble("PRICE"),
                        rs.getString("IMAGE_URL"), rs.getInt("CATEGORY_ID"), rs.getString("CATEGORY_NAME")));
            }
        }
        return products;
    }

    // stores the category ID only
    public void addProduct(Product p) throws SQLException {
        String sql = "INSERT INTO PRODUCTS (NAME, DESCRIPTION, PRICE, IMAGE_URL, CATEGORY_ID, CREATED_AT) "
                + "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement(sql)) {
            pst.setString(1, p.getName());
            pst.setString(2, p.getDescription());
            pst.setDouble(3, p.getPrice());
            pst.setString(4, p.getImagePath());
            pst.setInt(5, p.getCategoryId());
            pst.executeUpdate();
        }
    }

    public void deleteProduct(int id) throws SQLException {
        try (Connection con = DatabaseConnection.getConnection();
             PreparedStatement pst = con.prepareStatement("DELETE FROM PRODUCTS WHERE PRODUCT_ID = ?")) {
            pst.setInt(1, id);
            pst.executeUpdate();
        }
    }
}