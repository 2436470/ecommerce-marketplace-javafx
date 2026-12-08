package com.marketplace.products.controller;

import com.marketplace.products.model.Category;
import com.marketplace.products.model.Product;
import com.marketplace.products.model.ProductFilter;
import com.marketplace.products.service.CategoryService;
import com.marketplace.products.service.ProductService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.CurrencyUtils;
import com.marketplace.products.util.DialogUtils;
import com.marketplace.products.util.ImageUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

import java.util.List;

public class CatalogueController implements MainLayoutController.Refreshable {
    @FXML private TextField searchField;
    @FXML private ComboBox<Category> categoryFilterCombo;
    @FXML private TextField minPriceField;
    @FXML private TextField maxPriceField;
    @FXML private ComboBox<String> statusFilterCombo;
    @FXML private TilePane productTilePane;
    @FXML private Label noResultsLabel;
    @FXML private Label resultsSummaryLabel;

    private final ProductService productService = new ProductService();
    private final CategoryService categoryService = new CategoryService();

    @FXML
    public void initialize() {
        categoryFilterCombo.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All categories" : item.getName());
            }
        });
        categoryFilterCombo.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "All categories" : item.getName());
            }
        });

        statusFilterCombo.setItems(FXCollections.observableArrayList("", "In Stock", "Out of Stock", "Inactive"));
        statusFilterCombo.getSelectionModel().selectFirst();
        searchField.setOnAction(e -> performSearch());
    }

    @Override
    public void refresh() {
        var categories = FXCollections.observableArrayList(categoryService.getAll());
        categories.add(0, null);
        categoryFilterCombo.setItems(categories);
        if (categoryFilterCombo.getSelectionModel().isEmpty()) {
            categoryFilterCombo.getSelectionModel().selectFirst();
        }
        performSearch();
    }

    @FXML
    private void performSearch() {
        ProductFilter filter = new ProductFilter();
        filter.setSearchText(searchField.getText());
        filter.setCategoryId(categoryFilterCombo.getValue() == null ? null : categoryFilterCombo.getValue().getId());
        filter.setStatus(statusFilterCombo.getValue());
        filter.setIncludeInactive(false);

        try {
            filter.setMinPrice(minPriceField.getText().isBlank() ? null : Double.parseDouble(minPriceField.getText().trim()));
            filter.setMaxPrice(maxPriceField.getText().isBlank() ? null : Double.parseDouble(maxPriceField.getText().trim()));
        } catch (NumberFormatException e) {
            DialogUtils.error(searchField.getScene().getWindow(), "Invalid filter", "Price filters must be numeric.");
            return;
        }

        List<Product> products = productService.search(filter);
        renderProducts(products);
        boolean empty = products.isEmpty();
        noResultsLabel.setVisible(empty);
        noResultsLabel.setManaged(empty);
        resultsSummaryLabel.setText(products.size() + (products.size() == 1 ? " product" : " products"));
    }

    private void renderProducts(List<Product> products) {
        productTilePane.getChildren().clear();
        for (Product product : products) {
            productTilePane.getChildren().add(buildProductCard(product));
        }
    }

    private VBox buildProductCard(Product product) {
        ImageView imageView = new ImageView();
        imageView.setFitWidth(210);
        imageView.setFitHeight(170);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        ImageUtils.bindPreview(imageView, product.getPrimaryImagePath());

        StackPane imageShell = new StackPane(imageView);
        imageShell.getStyleClass().add("catalogue-card-image-shell");
        imageShell.setMinHeight(190);
        imageShell.setPrefHeight(190);

        Label statusPill = new Label(product.getAvailabilityStatus().getLabel());
        statusPill.getStyleClass().addAll("status-pill", switch (product.getAvailabilityStatus()) {
            case IN_STOCK -> "status-in-stock";
            case INACTIVE -> "status-inactive";
            case UNAVAILABLE -> "status-unavailable";
            default -> "status-out-stock";
        });
        StackPane.setAlignment(statusPill, Pos.TOP_RIGHT);
        StackPane.setMargin(statusPill, new Insets(12));
        imageShell.getChildren().add(statusPill);

        Label name = new Label(product.getName());
        name.getStyleClass().add("catalogue-card-title");
        name.setWrapText(true);

        Label categories = new Label(product.getCategoryDisplay());
        categories.getStyleClass().add("catalogue-card-meta");
        categories.setWrapText(true);

        Label description = new Label(shorten(product.getDescription(), 108));
        description.getStyleClass().add("catalogue-card-description");
        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(description, Priority.ALWAYS);

        Label price = new Label(CurrencyUtils.format(product.getPrice()));
        price.getStyleClass().addAll("price-label", "card-price-label");

        Label stock = new Label(product.getStockQuantity() + (product.getStockQuantity() == 1 ? " item" : " items"));
        stock.getStyleClass().add("catalogue-card-stock");

        Button viewButton = new Button("View");
        viewButton.getStyleClass().addAll("secondary-button", "small-pill-button");
        viewButton.setOnAction(e -> ViewNavigator.showProductDetails(product));

        Button editButton = new Button("Edit");
        editButton.getStyleClass().addAll("primary-button", "small-pill-button");
        editButton.setOnAction(e -> ViewNavigator.showEditProduct(product));

        Button archiveButton = new Button("Archive");
        archiveButton.getStyleClass().addAll("ghost-button", "small-pill-button");
        archiveButton.setOnAction(e -> handleArchive(product));

        HBox metaRow = new HBox(10, price, new Region(), stock);
        HBox.setHgrow(metaRow.getChildren().get(1), Priority.ALWAYS);
        metaRow.setAlignment(Pos.CENTER_LEFT);

        HBox actions = new HBox(8, viewButton, editButton, archiveButton);
        actions.getStyleClass().add("catalogue-card-actions");

        VBox card = new VBox(12, imageShell, name, categories, description, metaRow, actions);
        card.getStyleClass().add("catalogue-card");
        card.setPrefWidth(292);
        card.setMinWidth(292);
        card.setMaxWidth(292);
        card.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                ViewNavigator.showProductDetails(product);
            }
        });
        return card;
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        minPriceField.clear();
        maxPriceField.clear();
        statusFilterCombo.getSelectionModel().selectFirst();
        categoryFilterCombo.getSelectionModel().selectFirst();
        performSearch();
    }

    @FXML private void handleAddNew() { ViewNavigator.showAddProduct(); }
    @FXML private void handleViewInactive() { ViewNavigator.showInactiveProducts(); }
    @FXML private void handleManageCategories() { ViewNavigator.showCategories(); }

    private void handleArchive(Product product) {
        if (product == null) return;
        if (DialogUtils.confirm(searchField.getScene().getWindow(), "Archive product", "Archive " + product.getName() + "?")) {
            productService.archive(product);
            performSearch();
        }
    }

    private String shorten(String text, int maxLength) {
        if (text == null || text.isBlank()) {
            return "No description provided.";
        }
        String clean = text.trim().replaceAll("\\s+", " ");
        if (clean.length() <= maxLength) return clean;
        return clean.substring(0, Math.max(0, maxLength - 1)).trim() + "…";
    }
}
