package dao;

import database.DatabaseConnection;
import model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoryDAO {
    public List<Category> getAllCategories() throws SQLException {
        // Keep category dropdowns easy to scan, regardless of capitalization.
        String sql = """
                SELECT category_id, category_name
                FROM categories
                ORDER BY category_name COLLATE NOCASE
                """;
        List<Category> categories = new ArrayList<>();

        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                categories.add(mapCategory(rows));
            }
        }

        return categories;
    }

    public Optional<Category> findById(int categoryId) throws SQLException {
        if (categoryId <= 0) {
            throw new IllegalArgumentException("Category ID must be positive.");
        }

        String sql = """
                SELECT category_id, category_name
                FROM categories
                WHERE category_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, categoryId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(mapCategory(rows)) : Optional.empty();
            }
        }
    }

    public Optional<Category> findByName(String categoryName) throws SQLException {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            throw new IllegalArgumentException("Category name must not be blank.");
        }

        String sql = """
                SELECT category_id, category_name
                FROM categories
                WHERE category_name = ? COLLATE NOCASE
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, categoryName.trim());
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next() ? Optional.of(mapCategory(rows)) : Optional.empty();
            }
        }
    }

    public boolean saveCategory(Category category) throws SQLException {
        if (category == null || !category.isValid() || category.getCategoryId() != 0) {
            return false;
        }

        String sql = "INSERT INTO categories (category_name) VALUES (?)";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.getCategoryName().trim());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean updateCategory(Category category) throws SQLException {
        if (category == null || !category.isValid() || category.getCategoryId() <= 0) {
            return false;
        }

        String sql = """
                UPDATE categories
                SET category_name = ?
                WHERE category_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.getCategoryName().trim());
            statement.setInt(2, category.getCategoryId());
            return statement.executeUpdate() == 1;
        }
    }

    private static Category mapCategory(ResultSet rows) throws SQLException {
        Category category = new Category(
                rows.getInt("category_id"),
                rows.getString("category_name"));
        if (!category.isValid()) {
            throw new SQLException("Invalid category record: " + category.getCategoryId());
        }
        return category;
    }
}
