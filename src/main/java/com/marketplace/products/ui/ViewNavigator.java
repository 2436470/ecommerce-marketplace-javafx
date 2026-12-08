package com.marketplace.products.ui;

import com.marketplace.products.controller.MainLayoutController;
import com.marketplace.products.model.Product;

public final class ViewNavigator {
    private static MainLayoutController mainController;

    private ViewNavigator() { }

    public static void setMainController(MainLayoutController controller) {
        mainController = controller;
    }

    public static void showDashboard() {
        mainController.showDashboard();
    }

    public static void showCatalogue() {
        mainController.showCatalogue();
    }

    public static void showAddProduct() {
        mainController.showProductForm(null);
    }

    public static void showEditProduct(Product product) {
        mainController.showProductForm(product);
    }

    public static void showProductDetails(Product product) {
        mainController.showProductDetails(product);
    }

    public static void showCategories() {
        mainController.showCategories();
    }

    public static void showInactiveProducts() {
        mainController.showInactiveProducts();
    }

    public static void refreshCurrentView() {
        mainController.refreshCurrentView();
    }
}
