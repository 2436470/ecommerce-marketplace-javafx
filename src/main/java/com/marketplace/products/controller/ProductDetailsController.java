package com.marketplace.products.controller;

import com.marketplace.products.model.Product;
import com.marketplace.products.model.ProductImage;
import com.marketplace.products.service.ProductService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.CurrencyUtils;
import com.marketplace.products.util.DialogUtils;
import com.marketplace.products.util.ImageUtils;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class ProductDetailsController implements MainLayoutController.Refreshable {
    @FXML private Label idLabel;
    @FXML private Label nameLabel;
    @FXML private Label categoryLabel;
    @FXML private Label descriptionLabel;
    @FXML private Label priceLabel;
    @FXML private Label stockLabel;
    @FXML private Label statusLabel;
    @FXML private ImageView mainImageView;
    @FXML private FlowPane galleryPane;
    @FXML private VBox rootBox;
    @FXML private Button archiveButton;
    @FXML private Button deleteButton;

    private final ProductService productService = new ProductService();
    private Product product;
    private String selectedImagePath;

    public void setProduct(Product product) {
        this.product = productService.findById(product.getId());
        refresh();
    }

    @Override
    public void refresh() {
        if (product == null) return;
        Product fresh = productService.findById(product.getId());
        if (fresh != null) product = fresh;

        idLabel.setText(String.valueOf(product.getId()));
        nameLabel.setText(product.getName());
        categoryLabel.setText(product.getCategoryDisplay());
        descriptionLabel.setText(product.getDescription() == null || product.getDescription().isBlank()
                ? "No description was provided for this product."
                : product.getDescription());
        priceLabel.setText(CurrencyUtils.format(product.getPrice()));
        stockLabel.setText(String.valueOf(product.getStockQuantity()));

        statusLabel.setText(product.getAvailabilityStatus().getLabel());
        statusLabel.getStyleClass().removeAll("status-in-stock", "status-out-stock", "status-inactive", "status-unavailable");
        switch (product.getAvailabilityStatus()) {
            case IN_STOCK -> statusLabel.getStyleClass().add("status-in-stock");
            case INACTIVE -> statusLabel.getStyleClass().add("status-inactive");
            case UNAVAILABLE -> statusLabel.getStyleClass().add("status-unavailable");
            default -> statusLabel.getStyleClass().add("status-out-stock");
        }

        selectedImagePath = product.getPrimaryImagePath();
        ImageUtils.bindPreview(mainImageView, selectedImagePath);
        refreshGallery();

        boolean linked = productService.hasLinkedOrders(product);
        deleteButton.setDisable(linked);
        deleteButton.setText(linked ? "Delete blocked" : "Delete");
        archiveButton.setText(product.isActive() ? "Archive" : "Reactivate");
    }

    private void refreshGallery() {
        galleryPane.getChildren().clear();
        if (product.getImages().isEmpty()) {
            Label emptyLabel = new Label("No product images uploaded.");
            emptyLabel.getStyleClass().add("muted-label");
            galleryPane.getChildren().add(emptyLabel);
            return;
        }
        for (ProductImage image : product.getImages()) {
            ImageView thumb = new ImageView();
            thumb.setFitWidth(78);
            thumb.setFitHeight(78);
            thumb.setPreserveRatio(true);
            thumb.setSmooth(true);
            thumb.setUserData(image.getImagePath());
            ImageUtils.bindPreview(thumb, image.getImagePath());

            StackPane tile = new StackPane(thumb);
            tile.getStyleClass().add("gallery-tile");
            tile.setMinSize(94, 94);
            tile.setPrefSize(94, 94);
            tile.setMaxSize(94, 94);
            tile.setPadding(new Insets(8));
            StackPane.setAlignment(thumb, Pos.CENTER);
            if (image.getImagePath() != null && image.getImagePath().equals(selectedImagePath)) {
                tile.getStyleClass().add("gallery-tile-active");
            }
            tile.setOnMouseClicked(e -> {
                selectedImagePath = image.getImagePath();
                ImageUtils.bindPreview(mainImageView, image.getImagePath());
                refreshGallerySelection();
            });
            galleryPane.getChildren().add(tile);
        }
    }

    private void refreshGallerySelection() {
        for (var node : galleryPane.getChildren()) {
            node.getStyleClass().remove("gallery-tile-active");
            if (node instanceof StackPane tile) {
                for (var child : tile.getChildren()) {
                    if (child instanceof ImageView view) {
                        Object imagePath = view.getUserData();
                        if (selectedImagePath != null && selectedImagePath.equals(imagePath)) {
                            tile.getStyleClass().add("gallery-tile-active");
                        }
                    }
                }
            }
        }
    }

    @FXML private void handleEdit() { ViewNavigator.showEditProduct(product); }

    @FXML
    private void handleArchiveOrReactivate() {
        if (product.isActive()) {
            if (DialogUtils.confirm(rootBox.getScene().getWindow(), "Archive product", "Archive this product?")) {
                productService.archive(product);
                refresh();
            }
        } else {
            productService.reactivate(product);
            refresh();
        }
    }

    @FXML
    private void handleDelete() {
        if (!DialogUtils.confirm(rootBox.getScene().getWindow(), "Delete product", "Delete this product permanently?")) return;
        try {
            productService.delete(product);
            DialogUtils.info(rootBox.getScene().getWindow(), "Deleted", "Product deleted.");
            ViewNavigator.showCatalogue();
        } catch (Exception e) {
            DialogUtils.warning(rootBox.getScene().getWindow(), "Delete blocked", e.getMessage());
        }
    }

    @FXML private void handleBack() { ViewNavigator.showCatalogue(); }
}
