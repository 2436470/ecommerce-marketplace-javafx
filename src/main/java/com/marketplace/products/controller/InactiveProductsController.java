package com.marketplace.products.controller;

import com.marketplace.products.model.Product;
import com.marketplace.products.service.ProductService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.CurrencyUtils;
import com.marketplace.products.util.ImageUtils;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class InactiveProductsController implements MainLayoutController.Refreshable {
    @FXML private FlowPane productsPane;
    @FXML private Label emptyLabel;
    @FXML private Label countLabel;
    @FXML private VBox emptyStateBox;

    private final ProductService productService = new ProductService();

    @Override
    public void refresh() {
        productsPane.getChildren().clear();
        var products = productService.getInactiveProducts();
        boolean empty = products.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);
        emptyStateBox.setVisible(empty);
        emptyStateBox.setManaged(empty);
        countLabel.setText(products.size() + (products.size() == 1 ? " archived" : " archived"));
        for (Product product : products) {
            productsPane.getChildren().add(buildCard(product));
        }
    }

    private VBox buildCard(Product product) {
        ImageView image = new ImageView();
        image.setFitWidth(150);
        image.setFitHeight(120);
        image.setPreserveRatio(true);
        ImageUtils.bindPreview(image, product.getPrimaryImagePath());

        Label name = new Label(product.getName());
        name.getStyleClass().add("card-product-title");
        name.setWrapText(true);

        Label category = new Label(product.getCategoryDisplay());
        category.getStyleClass().add("card-meta");
        category.setWrapText(true);

        Label price = new Label(CurrencyUtils.format(product.getPrice()));
        price.getStyleClass().add("price-label");
        price.getStyleClass().add("card-price-label");

        Label status = new Label(product.getAvailabilityStatus().getLabel());
        status.getStyleClass().addAll("status-pill", "status-inactive");

        Button activate = new Button("Activate");
        activate.getStyleClass().addAll("primary-button", "small-pill-button");
        activate.setOnAction(e -> {
            productService.reactivate(product);
            refresh();
        });

        Button open = new Button("Open");
        open.getStyleClass().addAll("secondary-button", "small-pill-button");
        open.setOnAction(e -> ViewNavigator.showProductDetails(product));

        HBox actionRow = new HBox(8, activate, open);
        actionRow.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(10, image, status, name, category, price, actionRow);
        box.getStyleClass().add("inactive-card");
        box.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) ViewNavigator.showProductDetails(product);
        });
        return box;
    }

    @FXML private void handleBack() { ViewNavigator.showDashboard(); }
}
