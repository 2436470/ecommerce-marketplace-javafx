package com.marketplace.products.controller;

import com.marketplace.products.model.Product;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.FxUtils;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;

public class MainLayoutController {
    @FXML private BorderPane rootPane;
    @FXML private StackPane contentPane;
    @FXML private Button dashboardNavButton;
    @FXML private Button catalogueNavButton;
    @FXML private Button addProductNavButton;
    @FXML private Button categoriesNavButton;
    @FXML private Button inactiveNavButton;
    @FXML private Label sectionLabel;
    @FXML private Label sectionSubtitleLabel;

    private Runnable currentRefreshAction = () -> { };

    @FXML
    public void initialize() {
        ViewNavigator.setMainController(this);
        showDashboard();
    }

    public void showDashboard() {
        setActiveNav(dashboardNavButton, "Products Dashboard", "Overview, stock visibility, recent changes, and category performance");
        loadContent("/com/marketplace/products/view/dashboard.fxml");
    }

    public void showCatalogue() {
        setActiveNav(catalogueNavButton, "Catalogue", "Search, filter, edit, archive, and manage active products");
        loadContent("/com/marketplace/products/view/catalogue.fxml");
    }

    public void showCategories() {
        setActiveNav(categoriesNavButton, "Category Management", "Create, rename, and protect product categories from invalid deletes");
        loadContent("/com/marketplace/products/view/categories.fxml");
    }

    public void showInactiveProducts() {
        setActiveNav(inactiveNavButton, "Inactive Products", "Review archived products and reactivate them when needed");
        loadContent("/com/marketplace/products/view/inactive-products.fxml");
    }

    public void showProductDetails(Product product) {
        setActiveNav(catalogueNavButton, "Product Details", "View full product information, gallery images, stock status, and actions");
        loadContent("/com/marketplace/products/view/product-details.fxml", controller -> {
            ((ProductDetailsController) controller).setProduct(product);
            currentRefreshAction = ((ProductDetailsController) controller)::refresh;
        });
    }

    public void showProductForm(Product product) {
        boolean editing = product != null;
        setActiveNav(addProductNavButton,
                editing ? "Edit Product" : "Add Product",
                editing ? "Update product content, images, categories, and stock rules" : "Create a new catalogue product with validation and image management");
        loadContent("/com/marketplace/products/view/product-form.fxml", controller -> {
            ((ProductFormController) controller).setEditingProduct(product);
            currentRefreshAction = ((ProductFormController) controller)::refresh;
        });
    }

    public void refreshCurrentView() {
        currentRefreshAction.run();
    }

    @FXML
    private void handleProductsDashboard() {
        showDashboard();
    }

    @FXML
    private void handleCatalogue() {
        showCatalogue();
    }

    @FXML
    private void handleAddProduct() {
        showProductForm(null);
    }

    @FXML
    private void handleCategories() {
        showCategories();
    }

    @FXML
    private void handleInactiveProducts() {
        showInactiveProducts();
    }

    private void loadContent(String resource) {
        loadContent(resource, null);
    }

    private void loadContent(String resource, java.util.function.Consumer<Object> initializer) {
        try {
            FXMLLoader loader = FxUtils.loader(resource);
            Node node = loader.load();
            if (initializer != null) initializer.accept(loader.getController());
            Object controller = loader.getController();
            if (controller instanceof Refreshable refreshable) {
                currentRefreshAction = refreshable::refresh;
                refreshable.refresh();
            }
            contentPane.getChildren().setAll(node);
        } catch (Exception e) {
            throw new RuntimeException("Unable to load content: " + resource, e);
        }
    }

    private void setActiveNav(Button activeButton, String title, String subtitle) {
        Button[] buttons = {dashboardNavButton, catalogueNavButton, addProductNavButton, categoriesNavButton, inactiveNavButton};
        for (Button button : buttons) {
            if (button == null) continue;
            button.getStyleClass().removeAll("nav-button-active", "nav-button");
            button.getStyleClass().add(button == activeButton ? "nav-button-active" : "nav-button");
        }
        if (sectionLabel != null) sectionLabel.setText(title);
        if (sectionSubtitleLabel != null) sectionSubtitleLabel.setText(subtitle);
    }

    public interface Refreshable {
        void refresh();
    }
}
