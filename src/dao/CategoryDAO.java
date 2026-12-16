package dao;

import database.DatabaseConnection;
import model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO {
    public List<Category> getAllCategories() throws SQLException {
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
                Category category = new Category(
                        rows.getInt("category_id"),
                        rows.getString("category_name"));
                if (!category.isValid()) {
                    throw new SQLException("Invalid category record: " + category.getCategoryId());
                }
                categories.add(category);
            }
        }

        return categories;
    }
}
