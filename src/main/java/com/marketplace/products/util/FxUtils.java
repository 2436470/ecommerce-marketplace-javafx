package com.marketplace.products.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;

import java.io.IOException;

public final class FxUtils {
    private FxUtils() { }

    public static Parent load(String resource) {
        try {
            return FXMLLoader.load(FxUtils.class.getResource(resource));
        } catch (IOException e) {
            throw new RuntimeException("Failed to load FXML: " + resource, e);
        }
    }

    public static FXMLLoader loader(String resource) {
        return new FXMLLoader(FxUtils.class.getResource(resource));
    }
}
