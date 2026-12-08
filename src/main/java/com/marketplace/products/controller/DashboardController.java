package com.marketplace.products.controller;

import com.marketplace.products.model.DashboardStats;
import com.marketplace.products.model.Product;
import com.marketplace.products.service.ProductService;
import com.marketplace.products.ui.ViewNavigator;
import com.marketplace.products.util.CurrencyUtils;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

import java.util.List;
import java.util.Map;

public class DashboardController implements MainLayoutController.Refreshable {
    @FXML private VBox totalProductsCard;
    @FXML private VBox activeProductsCard;
    @FXML private VBox inactiveProductsCard;
    @FXML private VBox outOfStockCard;
    @FXML private Label totalProductsLabel;
    @FXML private Label activeProductsLabel;
    @FXML private Label inactiveProductsLabel;
    @FXML private Label outOfStockLabel;
    @FXML private TableView<Product> recentProductsTable;
    @FXML private TableColumn<Product, String> nameColumn;
    @FXML private TableColumn<Product, String> categoryColumn;
    @FXML private TableColumn<Product, String> priceColumn;
    @FXML private TableColumn<Product, String> statusColumn;
    @FXML private TableColumn<Product, Product> actionColumn;
    @FXML private BarChart<String, Number> categoryChart;
    @FXML private Label chartEmptyLabel;

    private final ProductService productService = new ProductService();

    @FXML
    public void initialize() {
        nameColumn.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getName()));
        categoryColumn.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getPrimaryCategoryName()));
        priceColumn.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(CurrencyUtils.format(data.getValue().getPrice())));
        statusColumn.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getAvailabilityStatus().getLabel()));

        nameColumn.setCellFactory(col -> buildWrappingCell("table-emphasis-cell"));
        categoryColumn.setCellFactory(col -> buildWrappingCell("table-subtle-cell"));

        statusColumn.setCellFactory(column -> new TableCell<>() {
            private final Label pill = new Label();
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                pill.setText(item);
                pill.getStyleClass().setAll("status-pill");
                switch (item) {
                    case "In Stock" -> pill.getStyleClass().add("status-in-stock");
                    case "Inactive" -> pill.getStyleClass().add("status-inactive");
                    case "Unavailable" -> pill.getStyleClass().add("status-unavailable");
                    default -> pill.getStyleClass().add("status-out-stock");
                }
                setGraphic(pill);
            }
        });
        actionColumn.setCellValueFactory(data -> new javafx.beans.property.SimpleObjectProperty<>(data.getValue()));
        actionColumn.setCellFactory(col -> new TableCell<>() {
            private final Hyperlink link = new Hyperlink("Open");
            {
                link.setOnAction(e -> ViewNavigator.showProductDetails(getItem()));
            }
            @Override protected void updateItem(Product item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : link);
            }
        });
        recentProductsTable.setRowFactory(table -> {
            TableRow<Product> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    ViewNavigator.showProductDetails(row.getItem());
                }
            });
            return row;
        });

        wireMetricCard(totalProductsCard, ViewNavigator::showCatalogue);
        wireMetricCard(activeProductsCard, ViewNavigator::showCatalogue);
        wireMetricCard(inactiveProductsCard, ViewNavigator::showInactiveProducts);
        wireMetricCard(outOfStockCard, ViewNavigator::showCatalogue);

        categoryChart.setAnimated(false);
        categoryChart.setLegendVisible(false);
        categoryChart.setCategoryGap(22);
        categoryChart.setBarGap(10);
        categoryChart.setHorizontalGridLinesVisible(true);
        categoryChart.setVerticalGridLinesVisible(false);
    }

    private void wireMetricCard(VBox card, Runnable action) {
        if (card == null) {
            return;
        }
        card.setOnMouseClicked(event -> action.run());
    }

    private TableCell<Product, String> buildWrappingCell(String extraClass) {
        return new TableCell<>() {
            private final Label label = new Label();
            {
                label.setWrapText(true);
                label.setMaxWidth(Double.MAX_VALUE);
                label.setAlignment(Pos.CENTER_LEFT);
                label.setTextAlignment(TextAlignment.LEFT);
                label.getStyleClass().add(extraClass);
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                label.setText(item);
                label.setPrefWidth(Math.max(0, getTableColumn().getWidth() - 18));
                setGraphic(label);
            }
        };
    }

    @Override
    public void refresh() {
        DashboardStats stats = productService.getDashboardStats();
        totalProductsLabel.setText(String.valueOf(stats.totalProducts()));
        activeProductsLabel.setText(String.valueOf(stats.activeProducts()));
        inactiveProductsLabel.setText(String.valueOf(stats.inactiveProducts()));
        outOfStockLabel.setText(String.valueOf(stats.outOfStockProducts()));

        List<Product> products = productService.getRecentProducts();
        recentProductsTable.setItems(FXCollections.observableArrayList(products));
        buildChart(productService.countProductsPerCategory());
    }

    private void buildChart(Map<String, Integer> data) {
        categoryChart.getData().clear();
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        boolean hasData = false;
        for (Map.Entry<String, Integer> entry : data.entrySet()) {
            int count = entry.getValue() == null ? 0 : entry.getValue();
            if (count > 0) {
                hasData = true;
            }
            series.getData().add(new XYChart.Data<>(entry.getKey(), count));
        }
        if (!data.isEmpty()) {
            categoryChart.getData().add(series);
        }
        chartEmptyLabel.setVisible(!hasData);
        chartEmptyLabel.setManaged(!hasData);
    }

    @FXML private void handleAddProduct() { ViewNavigator.showAddProduct(); }
    @FXML private void handleManageCategories() { ViewNavigator.showCategories(); }
    @FXML private void handleViewInactiveProducts() { ViewNavigator.showInactiveProducts(); }
}
