package com.marketplace.products.db;

import com.marketplace.products.config.AppPaths;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.List;

public final class DatabaseInitializer {
    private DatabaseInitializer() { }

    public static void initialize() {
        createTables();
        seedIfEmpty();
        ensureSampleImages();
    }

    private static void createTables() {
        try (Connection connection = DatabaseManager.getConnection();
             Statement statement = connection.createStatement()) {

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL UNIQUE
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS products (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        description TEXT,
                        price NUMERIC NOT NULL,
                        stock_quantity INTEGER NOT NULL,
                        active INTEGER NOT NULL DEFAULT 1,
                        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS product_categories (
                        product_id INTEGER NOT NULL,
                        category_id INTEGER NOT NULL,
                        PRIMARY KEY (product_id, category_id),
                        FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE,
                        FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS product_images (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        product_id INTEGER NOT NULL,
                        image_path TEXT NOT NULL,
                        primary_image INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS product_order_links (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        product_id INTEGER NOT NULL,
                        order_reference TEXT NOT NULL,
                        FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
                    )
                    """);
        } catch (Exception e) {
            throw new RuntimeException("Database initialization failed.", e);
        }
    }

    private static void seedIfEmpty() {
        try (Connection connection = DatabaseManager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM products")) {
            if (rs.next() && rs.getInt(1) > 0) return;

            connection.setAutoCommit(false);
            try {
                List<String> categories = List.of("Furniture", "Electronics", "Clothing", "Appliances");
                try (PreparedStatement ps = connection.prepareStatement("INSERT INTO categories(name) VALUES (?)")) {
                    for (String category : categories) {
                        ps.setString(1, category);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                int woodenChair = insertProduct(connection, "Wooden Chair", "Solid oak chair designed for modern dining spaces.", "49.99", 12, true);
                int wirelessHeadphones = insertProduct(connection, "Wireless Headphones", "Over-ear Bluetooth headphones with noise cancellation.", "99.99", 0, true);
                int coffeeTable = insertProduct(connection, "Coffee Table", "Compact coffee table with a walnut finish.", "39.99", 7, true);
                int blueTshirt = insertProduct(connection, "Blue T-Shirt", "Soft cotton T-shirt for everyday wear.", "19.99", 24, true);
                int tableLamp = insertProduct(connection, "Table Lamp", "Minimal desk lamp with a warm LED bulb.", "49.99", 14, false);
                int smartphone = insertProduct(connection, "Smartphone", "Flagship smartphone with vivid display and dual cameras.", "699.99", 3, false);
                int grayArmchair = insertProduct(connection, "Gray Armchair", "Comfortable lounge armchair in a neutral shade.", "199.99", 6, false);
                int blueTshirt2 = insertProduct(connection, "Blue T-Shirt", "Archived seasonal colour variant.", "19.99", 5, false);

                linkCategories(connection, woodenChair, 1);
                linkCategories(connection, wirelessHeadphones, 2);
                linkCategories(connection, coffeeTable, 1);
                linkCategories(connection, blueTshirt, 3);
                linkCategories(connection, tableLamp, 2);
                linkCategories(connection, smartphone, 2);
                linkCategories(connection, grayArmchair, 1);
                linkCategories(connection, blueTshirt2, 3);
                // multi category examples
                linkCategories(connection, smartphone, 4);
                linkCategories(connection, coffeeTable, 4);

                addImage(connection, woodenChair, imagePath("wooden-chair.png"), true);
                addImage(connection, wirelessHeadphones, imagePath("wireless-headphones.png"), true);
                addImage(connection, wirelessHeadphones, imagePath("wireless-headphones.png"), false);
                addImage(connection, coffeeTable, imagePath("coffee-table.png"), true);
                addImage(connection, blueTshirt, imagePath("blue-tshirt.png"), true);
                addImage(connection, tableLamp, imagePath("table-lamp.png"), true);
                addImage(connection, smartphone, imagePath("smartphone.png"), true);
                addImage(connection, grayArmchair, imagePath("gray-armchair.png"), true);
                addImage(connection, blueTshirt2, imagePath("blue-tshirt-2.png"), true);

                try (PreparedStatement ps = connection.prepareStatement("INSERT INTO product_order_links(product_id, order_reference) VALUES (?, ?)")) {
                    ps.setInt(1, wirelessHeadphones);
                    ps.setString(2, "ORD-2026-001");
                    ps.addBatch();

                    ps.setInt(1, woodenChair);
                    ps.setString(2, "ORD-2026-009");
                    ps.addBatch();
                    ps.executeBatch();
                }
                connection.commit();
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to seed sample data.", e);
        }
    }

    private static int insertProduct(Connection connection, String name, String description, String price, int stock, boolean active) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO products(name, description, price, stock_quantity, active) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setString(3, price);
            ps.setInt(4, stock);
            ps.setInt(5, active ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    private static void linkCategories(Connection connection, int productId, int categoryId) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement("INSERT INTO product_categories(product_id, category_id) VALUES (?, ?)")) {
            ps.setInt(1, productId);
            ps.setInt(2, categoryId);
            ps.executeUpdate();
        }
    }

    private static void addImage(Connection connection, int productId, String path, boolean primary) throws Exception {
        try (PreparedStatement ps = connection.prepareStatement(
                "INSERT INTO product_images(product_id, image_path, primary_image) VALUES (?, ?, ?)")) {
            ps.setInt(1, productId);
            ps.setString(2, path);
            ps.setInt(3, primary ? 1 : 0);
            ps.executeUpdate();
        }
    }

    private static void ensureSampleImages() {
        List<String> samples = List.of(
                "wooden-chair.png", "wireless-headphones.png", "coffee-table.png", "blue-tshirt.png",
                "table-lamp.png", "smartphone.png", "gray-armchair.png", "blue-tshirt-2.png"
        );
        for (String sample : samples) {
            Path target = AppPaths.imageDir().resolve(sample);
            if (Files.exists(target)) continue;
            try (InputStream is = DatabaseInitializer.class.getResourceAsStream("/com/marketplace/products/assets/sample/" + sample)) {
                if (is == null) continue;
                Files.copy(is, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                throw new RuntimeException("Unable to copy seed image: " + sample, e);
            }
        }
    }

    private static String imagePath(String fileName) {
        return AppPaths.imageDir().resolve(fileName).toString();
    }
}
