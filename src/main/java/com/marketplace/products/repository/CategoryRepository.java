package com.marketplace.products.repository;

import com.marketplace.products.db.DatabaseManager;
import com.marketplace.products.model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class CategoryRepository {

    public List<Category> findAllWithCounts() {
        String sql = """
                SELECT c.id, c.name, COUNT(pc.product_id) AS product_count
                FROM categories c
                LEFT JOIN product_categories pc ON pc.category_id = c.id
                LEFT JOIN products p ON p.id = pc.product_id
                GROUP BY c.id, c.name
                ORDER BY c.name
                """;
        List<Category> result = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Category(rs.getInt("id"), rs.getString("name"), rs.getInt("product_count")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load categories.", e);
        }
        return result;
    }

    public List<Category> findAll() {
        List<Category> result = new ArrayList<>();
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement("SELECT id, name FROM categories ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Category(rs.getInt("id"), rs.getString("name")));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load categories.", e);
        }
        return result;
    }

    public Category save(Category category) {
        try (Connection connection = DatabaseManager.getConnection()) {
            if (category.getId() == 0) {
                try (PreparedStatement ps = connection.prepareStatement("INSERT INTO categories(name) VALUES (?)", PreparedStatement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, category.getName());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) category.setId(keys.getInt(1));
                    }
                }
            } else {
                try (PreparedStatement ps = connection.prepareStatement("UPDATE categories SET name = ? WHERE id = ?")) {
                    ps.setString(1, category.getName());
                    ps.setInt(2, category.getId());
                    ps.executeUpdate();
                }
            }
            return category;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save category.", e);
        }
    }

    public boolean existsByName(String name, Integer ignoreId) {
        String sql = "SELECT COUNT(*) FROM categories WHERE lower(name) = lower(?)" + (ignoreId != null ? " AND id <> ?" : "");
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            if (ignoreId != null) ps.setInt(2, ignoreId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to validate category uniqueness.", e);
        }
    }

    public void delete(int categoryId) {
        String countSql = "SELECT COUNT(*) FROM product_categories WHERE category_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement countPs = connection.prepareStatement(countSql)) {
            countPs.setInt(1, categoryId);
            try (ResultSet rs = countPs.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    throw new IllegalStateException("Category cannot be deleted because products are assigned to it.");
                }
            }
            try (PreparedStatement ps = connection.prepareStatement("DELETE FROM categories WHERE id = ?")) {
                ps.setInt(1, categoryId);
                ps.executeUpdate();
            }
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete category.", e);
        }
    }
}
