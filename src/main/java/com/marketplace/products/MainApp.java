package com.marketplace.products;

import com.marketplace.products.db.DatabaseInitializer;
import com.marketplace.products.util.FxUtils;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import org.kordamp.bootstrapfx.BootstrapFX;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        DatabaseInitializer.initialize();
        stage.setTitle("Marketplace - Products Component");
        try {
            stage.getIcons().add(new Image(getClass().getResourceAsStream("/com/marketplace/products/assets/sample/wireless-headphones.png")));
        } catch (Exception ignored) { }

        Scene scene = new Scene(FxUtils.load("/com/marketplace/products/view/login.fxml"), 1220, 780);
        scene.getStylesheets().add(BootstrapFX.bootstrapFXStylesheet());
        scene.getStylesheets().add(getClass().getResource("/com/marketplace/products/css/app.css").toExternalForm());
        stage.setScene(scene);
        stage.setMinWidth(1180);
        stage.setMinHeight(760);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
