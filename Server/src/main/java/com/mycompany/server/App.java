
package com.mycompany.server;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * JavaFX App
 */
public class App extends Application {

    private static Scene scene;

    @Override
    public void start(Stage stage) throws IOException {
         
        scene = new Scene(loadFXML("MainLayout"), 1100, 720);
        stage.setTitle("Wishly Server Management");
        stage.setScene(scene);
        stage.show();
    }

    static void setRoot(String fxml) throws IOException {
        scene.setRoot(loadFXML(fxml));
    }

    private static Parent loadFXML(String fxml) throws IOException {
        return loader(fxml).load();
    }

    static FXMLLoader loader(String fxml) {
        URL url = App.class.getResource(
                "/com/mycompany/server/FXML/" + fxml + ".fxml"
        );

        if (url == null) {
            throw new IllegalStateException(
                    "there is no" + fxml + ".fxml inside FXML folder"
            );
        }

        return new FXMLLoader(url);
    }

    public static void main(String[] args) {
        launch();
    }
}
