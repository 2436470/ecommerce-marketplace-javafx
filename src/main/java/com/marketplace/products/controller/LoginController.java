package com.marketplace.products.controller;

import com.marketplace.products.util.DialogUtils;
import com.marketplace.products.util.FxUtils;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class LoginController {
    @FXML private StackPane rootPane;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;

    @FXML
    private void handleLogin() {
        if (emailField.getText().isBlank() || passwordField.getText().isBlank()) {
            DialogUtils.error(rootPane.getScene().getWindow(), "Missing details", "Please enter your email and password.");
            return;
        }
        Parent mainRoot = FxUtils.load("/com/marketplace/products/view/main-layout.fxml");
        rootPane.getScene().setRoot(mainRoot);
        Stage stage = (Stage) rootPane.getScene().getWindow();
        stage.sizeToScene();
        stage.centerOnScreen();
    }

    @FXML
    private void handleForgotPassword() {
        DialogUtils.info(rootPane.getScene().getWindow(), "Sign in help", "Use any non-empty email and password to enter the product workspace.");
    }
}
