package com.mycompany.server;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Product {

    public enum Category {
        ELECTRONICS(1, "Electronics"), BOOKS(2, "Books"), CLOTHING(3, "Clothing");

        private final int id;
        private final String title;

        Category(int id, String title) { this.id = id; this.title = title; }

        public int getId() { return id; }
        public String getTitle() { return title; }

        @Override
        public String toString() { return id + " - " + title; }
    }

    // In-memory list shared by the two pages
    public static final ObservableList<Product> ALL = FXCollections.observableArrayList();

    private final String name, description, imagePath;
    private final double price;
    private final Category category;

    public Product(String name, String description, double price,
                   Category category, String imagePath) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.imagePath = imagePath;
    }

    public String name() { return name; }
    public String description() { return description; }
    public double price() { return price; }
    public Category category() { return category; }
    public String imagePath() { return imagePath; }
}