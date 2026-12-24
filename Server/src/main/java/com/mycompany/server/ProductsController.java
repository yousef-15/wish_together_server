package com.mycompany.server;

import ServerClasses.ProductService;
import java.sql.SQLException;
import java.util.Vector;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import sharedClasses.Product;

public class ProductsController {

    @FXML private FlowPane grid;
    @FXML private ScrollPane scroll;
    @FXML private VBox emptyBox;

    private final ProductService service = new ProductService();

    @FXML
    public void initialize() {
        loadProducts();
    }

    @FXML
    private void onAddProduct() {
        MainLayoutController.get().showAddProduct();
    }

    private void loadProducts() {
        try {
            Vector<Product> products = service.getProducts();
            grid.getChildren().clear();
            for (Product p : products) {
                grid.getChildren().add(card(p));
            }
            boolean empty = products.isEmpty();
            emptyBox.setVisible(empty);
            emptyBox.setManaged(empty);
            scroll.setVisible(!empty);
            scroll.setManaged(!empty);
        } catch (SQLException e) {
            showError(e);
        }
    }

    private void delete(Product p) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Delete " + p.getName() + "?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        try {
            service.deleteProduct(p.getId());
            loadProducts();
        } catch (SQLException e) {
            showError(e);
        }
    }

    private VBox card(Product p) {
        StackPane frame = new StackPane();
        frame.getStyleClass().add("image-frame");
        if (p.getImagePath() != null) {
            frame.getChildren().add(new ImageView(new Image(p.getImagePath(), 208, 140, true, true)));
        }

        Button delete = new Button("Delete");
        delete.getStyleClass().add("delete-btn");
        delete.setMaxWidth(Double.MAX_VALUE);
        delete.setOnAction(e -> delete(p));

        VBox card = new VBox(8, frame,
                label(p.getName(), "product-name"),
                label(p.getCategoryName(), "category-pill"),
                label(String.format("%.2f EGP", p.getPrice()), "product-price"),
                delete);
        card.getStyleClass().add("product-card");
        return card;
    }

    private Label label(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        return l;
    }

    private void showError(SQLException e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
    }
}