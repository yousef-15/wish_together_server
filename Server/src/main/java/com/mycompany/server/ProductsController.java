package com.mycompany.server;

import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ProductsController {

    @FXML private FlowPane grid;
    @FXML private ScrollPane scroll;
    @FXML private VBox emptyBox;

    @FXML
    public void initialize() {
        Product.ALL.addListener((ListChangeListener<Product>) c -> render());
        render();
    }

    @FXML
    private void onAddProduct() {
        MainLayoutController.get().showAddProduct();
    }

    private void render() {
        grid.getChildren().setAll(Product.ALL.stream().map(this::card).collect(java.util.stream.Collectors.toList()));
        boolean empty = Product.ALL.isEmpty();
        emptyBox.setVisible(empty);
        emptyBox.setManaged(empty);
        scroll.setVisible(!empty);
        scroll.setManaged(!empty);
    }

    private VBox card(Product p) {
        ImageView image = new ImageView(new Image(p.imagePath(), 208, 140, true, true));
        StackPane frame = new StackPane(image);
        frame.getStyleClass().add("image-frame");

        Label name = label(p.name(), "product-name");
        Label category = label(p.category().toString(), "category-pill");
        Label price = label(String.format("%.2f EGP", p.price()), "product-price");

        Button delete = new Button("Delete");
        delete.getStyleClass().add("delete-btn");
        delete.setMaxWidth(Double.MAX_VALUE);
        delete.setOnAction(e -> Product.ALL.removeIf(x -> x == p));

        VBox card = new VBox(8, frame, name, category, price, delete);
        card.getStyleClass().add("product-card");
        return card;
    }

    private Label label(String text, String style) {
        Label l = new Label(text);
        l.getStyleClass().add(style);
        return l;
    }
}
