package com.mycompany.server;

import ServerClasses.ProductService;
import java.io.File;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import sharedClasses.Category;
import sharedClasses.Product;
import com.mycompany.server.MainLayoutController;

public class AddProductController {

    @FXML private TextField nameField, priceField;
    @FXML private TextArea descriptionArea;
    @FXML private ComboBox<Category> categoryBox;
    @FXML private ImageView preview;
    @FXML private Label fileLabel, errorLabel;

    private final ProductService service = new ProductService();
    private String imagePath;

    @FXML
    public void initialize() {
        try {
            categoryBox.getItems().setAll(service.getCategories());
        } catch (SQLException e) {
            e.printStackTrace();
            errorLabel.setText("Could not load categories: " + e.getMessage());
        }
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
        Category category = categoryBox.getValue();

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

        try {
            // id = 0 here, the database generates the real one
            service.addProduct(new Product(0, name, description, price, imagePath, category.getId(), category.getName()));
            MainLayoutController controller = MainLayoutController.get();
            controller.showProducts();
        } catch (SQLException e) {
            e.printStackTrace();
            errorLabel.setText("Could not save: " + e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        MainLayoutController.get().s;
    }
}