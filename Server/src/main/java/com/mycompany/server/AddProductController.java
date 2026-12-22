package com.mycompany.server;

import java.io.File;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

public class AddProductController {

    @FXML private TextField nameField, priceField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<Product.Category> categoryBox;
    @FXML private ImageView preview;
    @FXML private Label fileLabel, errorLabel;

    private String imagePath;

    @FXML
    public void initialize() {
        categoryBox.getItems().setAll(Product.Category.values());
    }

    @FXML
    private void onChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose product image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        File file = chooser.showOpenDialog(nameField.getScene().getWindow());
        if (file == null) return;

        imagePath = file.toURI().toString();
        fileLabel.setText(file.getName());
        preview.setImage(new Image(imagePath, 160, 110, true, true));
    }

    @FXML
    private void onSave() {
        String name = nameField.getText().trim();
        String description = descriptionArea.getText().trim();
        Product.Category category = categoryBox.getValue();

        if (name.isEmpty() || description.isEmpty() || category == null || imagePath == null) {
            errorLabel.setText("Fill in all fields and choose an image.");
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceField.getText().trim());
        } catch (NumberFormatException e) {
            price = -1;
        }
        if (!(price > 0) || Double.isInfinite(price)) {
            errorLabel.setText("Price must be a number greater than 0.");
            return;
        }

        // category.getId() gives 1, 2 or 3 when you send it to the server / database
        Product.ALL.add(new Product(name, description, price, category, imagePath));
        MainLayoutController.get().showProducts();
    }

    @FXML
    private void onCancel() {
        MainLayoutController.get().showProducts();
    }
}
