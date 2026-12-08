package com.marketplace.products.controller;

import com.marketplace.products.model.Category;
import com.marketplace.products.service.CategoryService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.DialogUtils;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Optional;

public class CategoriesController implements MainLayoutController.Refreshable {
    @FXML private TableView<Category> categoryTable;
    @FXML private TableColumn<Category, String> nameColumn;
    @FXML private TableColumn<Category, String> countColumn;
    @FXML private TableColumn<Category, Category> actionColumn;
    @FXML private Label summaryLabel;

    private final CategoryService categoryService = new CategoryService();

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        countColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getProductCount() + " products"));
        actionColumn.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Button edit = new Button("Edit");
            private final Button delete = new Button("Delete");
            private final javafx.scene.layout.HBox box = new javafx.scene.layout.HBox(8, edit, delete);
            {
                edit.getStyleClass().addAll("secondary-button", "small-pill-button");
                delete.getStyleClass().addAll("danger-button", "small-pill-button");
                edit.setOnAction(e -> promptAndSave(getItem()));
                delete.setOnAction(e -> handleDelete(getItem()));
            }
            @Override protected void updateItem(Category item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : box);
            }
        });
    }

    @Override
    public void refresh() {
        var categories = FXCollections.observableArrayList(categoryService.getAllWithCounts());
        categoryTable.setItems(categories);
        summaryLabel.setText(categories.size() + (categories.size() == 1 ? " category" : " categories"));
    }

    @FXML
    private void handleAddCategory() {
        promptAndSave(null);
    }

    @FXML
    private void handleBack() {
        ViewNavigator.showDashboard();
    }

    private void promptAndSave(Category category) {
        TextInputDialog dialog = new TextInputDialog(category == null ? "" : category.getName());
        dialog.setTitle(category == null ? "Add category" : "Edit category");
        dialog.setHeaderText(category == null ? "Create a new category" : "Rename category");
        dialog.setContentText("Category name:");
        dialog.getEditor().setPromptText("Enter category name");
        Optional<String> result = dialog.showAndWait();
        result.ifPresent(name -> {
            try {
                Category toSave = category == null ? new Category() : new Category(category.getId(), name);
                if (category == null) toSave.setName(name);
                categoryService.save(toSave);
                refresh();
            } catch (Exception e) {
                DialogUtils.error(categoryTable.getScene().getWindow(), "Category error", e.getMessage());
            }
        });
    }

    private void handleDelete(Category category) {
        if (category == null) return;
        if (!DialogUtils.confirm(categoryTable.getScene().getWindow(), "Delete category", "Delete " + category.getName() + "?")) {
            return;
        }
        try {
            categoryService.delete(category);
            refresh();
        } catch (Exception e) {
            DialogUtils.warning(categoryTable.getScene().getWindow(), "Cannot delete category", e.getMessage());
        }
    }
}
