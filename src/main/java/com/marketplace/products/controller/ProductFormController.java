package com.marketplace.products.controller;

import com.marketplace.products.model.Category;
import com.marketplace.products.model.Product;
import com.marketplace.products.model.ProductImage;
import com.marketplace.products.service.CategoryService;
import com.marketplace.products.service.ProductService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.DialogUtils;
import com.marketplace.products.util.ImageUtils;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductFormController implements MainLayoutController.Refreshable {
    @FXML private Label pageTitleLabel;
    @FXML private TextField productNameField;
    @FXML private TextArea descriptionArea;
    @FXML private TextField priceField;
    @FXML private TextField stockField;
    @FXML private CheckBox activeToggle;
    @FXML private Label computedStatusLabel;
    @FXML private ImageView primaryImageView;
    @FXML private FlowPane categoriesPane;
    @FXML private FlowPane thumbnailsPane;
    @FXML private VBox rootBox;
    @FXML private Button saveButton;
    @FXML private Label helperLabel;
    @FXML private Label formModeLabel;
    @FXML private Label selectedCategoriesLabel;
    @FXML private Label imageHintLabel;

    private final ProductService productService = new ProductService();
    private final CategoryService categoryService = new CategoryService();

    private Product editingProduct;
    private Product originalSnapshot;
    private final List<ProductImage> stagedImages = new ArrayList<>();

    @FXML
    public void initialize() {
        stockField.textProperty().addListener((obs, oldValue, newValue) -> updateComputedStatus());
        activeToggle.selectedProperty().addListener((obs, oldValue, newValue) -> updateComputedStatus());
        priceField.textProperty().addListener((obs, oldValue, newValue) -> clearInvalid(priceField));
        stockField.textProperty().addListener((obs, oldValue, newValue) -> clearInvalid(stockField));
        productNameField.textProperty().addListener((obs, oldValue, newValue) -> clearInvalid(productNameField));
    }

    public void setEditingProduct(Product product) {
        this.editingProduct = product == null ? null : productService.findById(product.getId());
        this.originalSnapshot = this.editingProduct == null ? null : this.editingProduct.copy();
        refresh();
    }

    @Override
    public void refresh() {
        loadCategories();
        stagedImages.clear();

        if (editingProduct == null) {
            pageTitleLabel.setText("Add New Product");
            formModeLabel.setText("Create Mode");
            saveButton.setText("Add Product");
            helperLabel.setText("Create a new catalogue product with validation, multi-category assignment, and managed image previews.");
            imageHintLabel.setText("Upload up to 6 product photos. The first image is used as the default cover until you choose another one.");
            productNameField.clear();
            descriptionArea.clear();
            priceField.clear();
            stockField.setText("0");
            activeToggle.setSelected(true);
        } else {
            pageTitleLabel.setText("Edit Product");
            formModeLabel.setText("Edit Mode");
            saveButton.setText("Save Changes");
            helperLabel.setText("Update the product details. The system compares the original data and warns you if no changes were made.");
            imageHintLabel.setText("Click a thumbnail to promote it to the cover image. Remove individual images or clear the full gallery.");
            productNameField.setText(editingProduct.getName());
            descriptionArea.setText(editingProduct.getDescription());
            priceField.setText(editingProduct.getPrice().toPlainString());
            stockField.setText(String.valueOf(editingProduct.getStockQuantity()));
            activeToggle.setSelected(editingProduct.isActive());
            stagedImages.addAll(copyImages(editingProduct.getImages()));
        }
        clearAllValidation();
        categoriesPane.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("error"), false);
        renderImages();
        updateSelectedCategoriesLabel();
        updateComputedStatus();
    }

    private void loadCategories() {
        categoriesPane.getChildren().clear();
        List<Category> allCategories = categoryService.getAll();
        for (Category category : allCategories) {
            CheckBox checkBox = new CheckBox(category.getName());
            checkBox.setUserData(category);
            checkBox.getStyleClass().add("category-check");
            if (editingProduct != null && editingProduct.getCategories().stream().anyMatch(c -> c.getId() == category.getId())) {
                checkBox.setSelected(true);
            }
            checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                updateSelectedCategoriesLabel();
                if (newVal) {
                    categoriesPane.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("error"), false);
                }
            });
            categoriesPane.getChildren().add(checkBox);
        }
    }

    @FXML
    private void handleChooseImages() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose product images");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        List<File> files = chooser.showOpenMultipleDialog(rootBox.getScene().getWindow());
        if (files == null || files.isEmpty()) return;

        if (stagedImages.size() + files.size() > 6) {
            DialogUtils.warning(rootBox.getScene().getWindow(), "Image limit", "You can keep a maximum of 6 images per product.");
            return;
        }

        List<String> warnings = new ArrayList<>();
        for (File file : files) {
            try {
                ProductImage imported = ImageUtils.importImage(file, stagedImages.isEmpty());
                if (stagedImages.isEmpty()) imported.setPrimaryImage(true);
                stagedImages.add(imported);
            } catch (Exception e) {
                warnings.add(file.getName());
            }
        }
        ensureSinglePrimary();
        renderImages();
        if (!warnings.isEmpty()) {
            DialogUtils.warning(rootBox.getScene().getWindow(), "Image upload warning", "Some images could not be imported: " + String.join(", ", warnings));
        }
    }

    @FXML
    private void handleRemoveAllImages() {
        stagedImages.clear();
        renderImages();
    }

    @FXML
    private void handleCancel() {
        if (editingProduct == null) ViewNavigator.showDashboard();
        else ViewNavigator.showProductDetails(editingProduct);
    }

    @FXML
    private void handleSave() {
        Product product = new Product();
        if (editingProduct != null) product.setId(editingProduct.getId());
        product.setName(productNameField.getText() == null ? "" : productNameField.getText().trim());
        product.setDescription(descriptionArea.getText() == null ? "" : descriptionArea.getText().trim());

        try {
            product.setPrice(priceField.getText().isBlank() ? null : new BigDecimal(priceField.getText().trim()));
        } catch (Exception e) {
            product.setPrice(new BigDecimal("-1"));
        }
        try {
            product.setStockQuantity(stockField.getText().isBlank() ? -1 : Integer.parseInt(stockField.getText().trim()));
        } catch (Exception e) {
            product.setStockQuantity(-1);
        }
        product.setActive(activeToggle.isSelected());

        for (var node : categoriesPane.getChildren()) {
            if (node instanceof CheckBox cb && cb.isSelected()) {
                product.getCategories().add((Category) cb.getUserData());
            }
        }
        ensureSinglePrimary();
        product.setImages(copyImages(stagedImages));

        try {
            Product saved = productService.save(product, originalSnapshot);
            DialogUtils.info(rootBox.getScene().getWindow(), "Saved", "Product saved successfully.");
            ViewNavigator.showProductDetails(saved);
        } catch (IllegalArgumentException e) {
            highlightInvalidFields(product);
            DialogUtils.error(rootBox.getScene().getWindow(), "Validation error", e.getMessage());
        } catch (Exception e) {
            DialogUtils.error(rootBox.getScene().getWindow(), "System error", "The product could not be saved. " + e.getMessage());
        }
    }

    private void highlightInvalidFields(Product product) {
        markInvalid(productNameField, product.getName() == null || product.getName().isBlank());
        markInvalid(priceField, product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0);
        markInvalid(stockField, product.getStockQuantity() < 0);
        categoriesPane.pseudoClassStateChanged(javafx.css.PseudoClass.getPseudoClass("error"), product.getCategories().isEmpty());
    }

    private void markInvalid(Control control, boolean invalid) {
        if (control == null) return;
        if (invalid) {
            if (!control.getStyleClass().contains("input-error")) control.getStyleClass().add("input-error");
        } else {
            control.getStyleClass().remove("input-error");
        }
    }

    private void clearInvalid(Control control) {
        if (control != null) control.getStyleClass().remove("input-error");
    }

    private void clearAllValidation() {
        clearInvalid(productNameField);
        clearInvalid(priceField);
        clearInvalid(stockField);
    }

    private void updateComputedStatus() {
        boolean active = activeToggle.isSelected();
        int stock = -1;
        try { stock = Integer.parseInt(stockField.getText().trim()); } catch (Exception ignored) { }
        String label = !active ? "Inactive" : stock < 0 ? "Unavailable" : stock == 0 ? "Out of Stock" : "In Stock";
        computedStatusLabel.setText(label);
        computedStatusLabel.getStyleClass().removeAll("status-in-stock", "status-out-stock", "status-inactive", "status-unavailable");
        if ("In Stock".equals(label)) computedStatusLabel.getStyleClass().add("status-in-stock");
        else if ("Inactive".equals(label)) computedStatusLabel.getStyleClass().add("status-inactive");
        else if ("Unavailable".equals(label)) computedStatusLabel.getStyleClass().add("status-unavailable");
        else computedStatusLabel.getStyleClass().add("status-out-stock");
    }

    private void renderImages() {
        ensureSinglePrimary();
        String primary = stagedImages.isEmpty() ? null : stagedImages.stream().filter(ProductImage::isPrimaryImage).findFirst().orElse(stagedImages.get(0)).getImagePath();
        ImageUtils.bindPreview(primaryImageView, primary);
        thumbnailsPane.getChildren().clear();
        for (ProductImage image : stagedImages) {
            ImageView thumb = new ImageView();
            thumb.setFitWidth(82);
            thumb.setFitHeight(82);
            thumb.setPreserveRatio(true);
            ImageUtils.bindPreview(thumb, image.getImagePath());

            Label caption = new Label(image.isPrimaryImage() ? "Cover image" : "Click to set cover");
            caption.getStyleClass().add("thumb-caption");

            Button makePrimary = new Button(image.isPrimaryImage() ? "Primary" : "Make cover");
            makePrimary.getStyleClass().addAll(image.isPrimaryImage() ? "secondary-button" : "ghost-button", "small-pill-button");
            makePrimary.setDisable(image.isPrimaryImage());
            makePrimary.setOnAction(e -> {
                setPrimaryImage(image);
                renderImages();
            });

            Button remove = new Button("Remove");
            remove.getStyleClass().addAll("tiny-link");
            remove.setOnAction(e -> {
                stagedImages.remove(image);
                ensureSinglePrimary();
                renderImages();
            });

            HBox actions = new HBox(6, makePrimary, remove);
            actions.setAlignment(Pos.CENTER);
            VBox box = new VBox(8, thumb, caption, actions);
            box.getStyleClass().add("thumb-card");
            if (image.isPrimaryImage()) box.getStyleClass().add("thumb-card-primary");
            box.setOnMouseClicked(e -> {
                setPrimaryImage(image);
                renderImages();
            });
            thumbnailsPane.getChildren().add(box);
        }
    }

    private void setPrimaryImage(ProductImage target) {
        for (ProductImage image : stagedImages) {
            image.setPrimaryImage(image == target);
        }
    }

    private void ensureSinglePrimary() {
        boolean foundPrimary = false;
        for (ProductImage image : stagedImages) {
            if (image.isPrimaryImage() && !foundPrimary) {
                foundPrimary = true;
            } else {
                image.setPrimaryImage(false);
            }
        }
        if (!foundPrimary && !stagedImages.isEmpty()) {
            stagedImages.get(0).setPrimaryImage(true);
        }
    }

    private List<ProductImage> copyImages(List<ProductImage> images) {
        List<ProductImage> copies = new ArrayList<>();
        for (ProductImage image : images) {
            copies.add(new ProductImage(image.getId(), image.getProductId(), image.getImagePath(), image.isPrimaryImage()));
        }
        return copies;
    }

    private void updateSelectedCategoriesLabel() {
        long selected = categoriesPane.getChildren().stream()
                .filter(node -> node instanceof CheckBox cb && cb.isSelected())
                .count();
        selectedCategoriesLabel.setText(selected + (selected == 1 ? " selected" : " selected"));
    }
}
