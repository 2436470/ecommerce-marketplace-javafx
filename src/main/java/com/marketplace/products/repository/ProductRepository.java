package com.marketplace.products.repository;

import com.marketplace.products.db.DatabaseManager;
import com.marketplace.products.model.*;

import java.sql.*;
import java.util.*;

public class ProductRepository {

    public List<Product> findRecentProducts(int limit, boolean includeInactive) {
        String sql = """
                SELECT id, name, description, price, stock_quantity, active
                FROM products
                WHERE (? = 1 OR active = 1)
                ORDER BY datetime(updated_at) DESC, id DESC
                LIMIT ?
                """;
        List<Product> products = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, includeInactive ? 1 : 0);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProductRow(rs));
                }
            }
            loadRelations(connection, products);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load recent products.", e);
        }
        return products;
    }

    public DashboardStats getDashboardStats() {
        try (Connection connection = DatabaseManager.getConnection();
             Statement st = connection.createStatement()) {
            int total = readCount(st.executeQuery("SELECT COUNT(*) FROM products"));
            int active = readCount(st.executeQuery("SELECT COUNT(*) FROM products WHERE active = 1"));
            int inactive = readCount(st.executeQuery("SELECT COUNT(*) FROM products WHERE active = 0"));
            int outOfStock = readCount(st.executeQuery("SELECT COUNT(*) FROM products WHERE active = 1 AND stock_quantity = 0"));
            return new DashboardStats(total, active, inactive, outOfStock);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load dashboard statistics.", e);
        }
    }

    public Map<String, Integer> countProductsPerPrimaryCategory() {
        String sql = """
                SELECT c.name, COUNT(DISTINCT p.id) AS total
                FROM categories c
                LEFT JOIN product_categories pc ON pc.category_id = c.id
                LEFT JOIN products p ON p.id = pc.product_id AND p.active = 1
                GROUP BY c.id, c.name
                ORDER BY total DESC, c.name ASC
                """;
        Map<String, Integer> result = new LinkedHashMap<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(rs.getString("name"), rs.getInt("total"));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to count products per category.", e);
        }
        return result;
    }

    public List<Product> search(ProductFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT DISTINCT p.id, p.name, p.description, p.price, p.stock_quantity, p.active
                FROM products p
                LEFT JOIN product_categories pc ON pc.product_id = p.id
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();

        if (!filter.isIncludeInactive()) {
            sql.append(" AND p.active = 1");
        }
        if (filter.getSearchText() != null && !filter.getSearchText().isBlank()) {
            sql.append(" AND (lower(p.name) LIKE ? OR lower(coalesce(p.description, '')) LIKE ?)");
            String query = "%" + filter.getSearchText().trim().toLowerCase() + "%";
            params.add(query);
            params.add(query);
        }
        if (filter.getCategoryId() != null) {
            sql.append(" AND pc.category_id = ?");
            params.add(filter.getCategoryId());
        }
        if (filter.getMinPrice() != null) {
            sql.append(" AND p.price >= ?");
            params.add(filter.getMinPrice());
        }
        if (filter.getMaxPrice() != null) {
            sql.append(" AND p.price <= ?");
            params.add(filter.getMaxPrice());
        }
        if (filter.getStatus() != null && !filter.getStatus().isBlank()) {
            switch (filter.getStatus()) {
                case "In Stock" -> sql.append(" AND p.active = 1 AND p.stock_quantity > 0");
                case "Out of Stock" -> sql.append(" AND p.active = 1 AND p.stock_quantity = 0");
                case "Inactive" -> sql.append(" AND p.active = 0");
            }
        }
        sql.append(" ORDER BY p.id DESC");

        List<Product> result = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object value = params.get(i);
                if (value instanceof Integer v) ps.setInt(i + 1, v);
                else if (value instanceof Double v) ps.setDouble(i + 1, v);
                else ps.setString(i + 1, String.valueOf(value));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapProductRow(rs));
            }
            loadRelations(connection, result);
        } catch (Exception e) {
            throw new RuntimeException("Failed to search products.", e);
        }
        return result;
    }

    public Product findById(int productId) {
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT id, name, description, price, stock_quantity, active FROM products WHERE id = ?")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Product product = mapProductRow(rs);
                loadRelations(connection, List.of(product));
                return product;
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load product.", e);
        }
    }

    public Product save(Product product) {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (product.getId() == 0) {
                    try (PreparedStatement ps = connection.prepareStatement(
                            "INSERT INTO products(name, description, price, stock_quantity, active, updated_at) VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)",
                            Statement.RETURN_GENERATED_KEYS)) {
                        bindProduct(ps, product, false);
                        ps.executeUpdate();
                        try (ResultSet keys = ps.getGeneratedKeys()) {
                            if (keys.next()) product.setId(keys.getInt(1));
                        }
                    }
                } else {
                    try (PreparedStatement ps = connection.prepareStatement(
                            "UPDATE products SET name = ?, description = ?, price = ?, stock_quantity = ?, active = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
                        bindProduct(ps, product, true);
                        ps.executeUpdate();
                    }
                }

                replaceCategories(connection, product);
                replaceImages(connection, product);
                connection.commit();
                return findById(product.getId());
            } catch (Exception e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save product.", e);
        }
    }

    public void archive(int productId) {
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("UPDATE products SET active = 0, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setInt(1, productId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Product not found.");
        } catch (Exception e) {
            throw new RuntimeException("Failed to archive product.", e);
        }
    }

    public void reactivate(int productId) {
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("UPDATE products SET active = 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?")) {
            ps.setInt(1, productId);
            if (ps.executeUpdate() == 0) throw new IllegalArgumentException("Product not found.");
        } catch (Exception e) {
            throw new RuntimeException("Failed to reactivate product.", e);
        }
    }

    public boolean hasLinkedOrders(int productId) {
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT COUNT(*) FROM product_order_links WHERE product_id = ?")) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to check linked orders.", e);
        }
    }

    public void delete(int productId) {
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("DELETE FROM products WHERE id = ?")) {
            ps.setInt(1, productId);
            int updated = ps.executeUpdate();
            if (updated == 0) throw new IllegalArgumentException("Product not found.");
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete product.", e);
        }
    }

    private void replaceCategories(Connection connection, Product product) throws Exception {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM product_categories WHERE product_id = ?")) {
            delete.setInt(1, product.getId());
            delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement("INSERT INTO product_categories(product_id, category_id) VALUES (?, ?)")) {
            for (Category category : product.getCategories()) {
                insert.setInt(1, product.getId());
                insert.setInt(2, category.getId());
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private void replaceImages(Connection connection, Product product) throws Exception {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM product_images WHERE product_id = ?")) {
            delete.setInt(1, product.getId());
            delete.executeUpdate();
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO product_images(product_id, image_path, primary_image) VALUES (?, ?, ?)")) {
            boolean assignedPrimary = false;
            for (int i = 0; i < product.getImages().size(); i++) {
                ProductImage image = product.getImages().get(i);
                boolean primary = image.isPrimaryImage() && !assignedPrimary;
                if (!assignedPrimary && i == product.getImages().size() - 1) {
                    primary = true;
                }
                if (primary) {
                    assignedPrimary = true;
                }
                insert.setInt(1, product.getId());
                insert.setString(2, image.getImagePath());
                insert.setInt(3, primary ? 1 : 0);
                insert.addBatch();
            }
            insert.executeBatch();
        }
    }

    private int readCount(ResultSet rs) throws Exception {
        return rs.next() ? rs.getInt(1) : 0;
    }

    private Product mapProductRow(ResultSet rs) throws Exception {
        return new Product(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBigDecimal("price"),
                rs.getInt("stock_quantity"),
                rs.getInt("active") == 1
        );
    }

    private void loadRelations(Connection connection, List<Product> products) throws Exception {
        if (products.isEmpty()) return;
        Map<Integer, Product> map = new LinkedHashMap<>();
        for (Product p : products) {
            p.getCategories().clear();
            p.getImages().clear();
            map.put(p.getId(), p);
        }

        String ids = String.join(",", Collections.nCopies(products.size(), "?"));

        try (PreparedStatement ps = connection.prepareStatement("""
                SELECT pc.product_id, c.id, c.name
                FROM product_categories pc
                JOIN categories c ON c.id = pc.category_id
                WHERE pc.product_id IN (""" + ids + ") ORDER BY c.name")) {
            int idx = 1;
            for (Product p : products) ps.setInt(idx++, p.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product product = map.get(rs.getInt("product_id"));
                    product.getCategories().add(new Category(rs.getInt("id"), rs.getString("name")));
                }
            }
        }

        try (PreparedStatement ps = connection.prepareStatement("""
                SELECT id, product_id, image_path, primary_image
                FROM product_images
                WHERE product_id IN (""" + ids + ") ORDER BY primary_image DESC, id ASC")) {
            int idx = 1;
            for (Product p : products) ps.setInt(idx++, p.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Product product = map.get(rs.getInt("product_id"));
                    product.getImages().add(new ProductImage(
                            rs.getInt("id"),
                            rs.getInt("product_id"),
                            rs.getString("image_path"),
                            rs.getInt("primary_image") == 1
                    ));
                }
            }
        }
    }

    private void bindProduct(PreparedStatement ps, Product product, boolean includeId) throws SQLException {
        ps.setString(1, product.getName());
        ps.setString(2, product.getDescription());
        ps.setBigDecimal(3, product.getPrice());
        ps.setInt(4, product.getStockQuantity());
        ps.setInt(5, product.isActive() ? 1 : 0);
        if (includeId) ps.setInt(6, product.getId());
    }
}
