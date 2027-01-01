package dao;

import database.DatabaseConnection;
import model.Role;
import model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDAO {
    public boolean saveUser(User user) throws SQLException {
        if (user == null || !user.isValid()) {
            return false;
        }

        String sql = """
                INSERT INTO users (full_name, email, password_hash, role)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, user.getFullName());
            statement.setString(2, user.getEmail());
            statement.setString(3, user.getPasswordHash());
            statement.setString(4, user.getRole().name());
            return statement.executeUpdate() == 1;
        }
    }

    public Optional<User> findByEmail(String email) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email must not be blank.");
        }

        String sql = """
                SELECT user_id, full_name, email, password_hash, role, created_at,
                       bio, department
                FROM users
                WHERE email = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }

                return Optional.of(new User(
                        rows.getInt("user_id"),
                        rows.getString("full_name"),
                        rows.getString("email"),
                        rows.getString("password_hash"),
                        Role.valueOf(rows.getString("role")),
                        LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T')),
                        rows.getString("bio"),
                        rows.getString("department")
                ));
            }
        }
    }

    public Optional<User> findById(int userId) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        String sql = """
                SELECT user_id, full_name, email, password_hash, role, created_at,
                       bio, department
                FROM users
                WHERE user_id = ?
                """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet rows = statement.executeQuery()) {
                if (!rows.next()) {
                    return Optional.empty();
                }

                return Optional.of(new User(
                        rows.getInt("user_id"),
                        rows.getString("full_name"),
                        rows.getString("email"),
                        rows.getString("password_hash"),
                        Role.valueOf(rows.getString("role")),
                        LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T')),
                        rows.getString("bio"),
                        rows.getString("department")
                ));
            }
        }
    }

    public List<User> findAll() throws SQLException {
        // Sort names case-insensitively; user_id makes duplicate names deterministic.
        String sql = """
                SELECT user_id, full_name, email, password_hash, role, created_at,
                       bio, department
                FROM users
                ORDER BY full_name COLLATE NOCASE, user_id
                """;
        List<User> users = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                users.add(new User(
                        rows.getInt("user_id"),
                        rows.getString("full_name"),
                        rows.getString("email"),
                        rows.getString("password_hash"),
                        Role.valueOf(rows.getString("role")),
                        LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T')),
                        rows.getString("bio"),
                        rows.getString("department")
                ));
            }
        }
        return users;
    }

    public List<User> findByRole(Role role) throws SQLException {
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null.");
        }

        // Use the same alphabetical order in role-specific pickers.
        String sql = """
                SELECT user_id, full_name, email, password_hash, role, created_at,
                       bio, department
                FROM users
                WHERE role = ?
                ORDER BY full_name COLLATE NOCASE, user_id
                """;
        List<User> users = new ArrayList<>();
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role.name());
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    users.add(new User(
                            rows.getInt("user_id"),
                            rows.getString("full_name"),
                            rows.getString("email"),
                            rows.getString("password_hash"),
                            Role.valueOf(rows.getString("role")),
                            LocalDateTime.parse(rows.getString("created_at").replace(' ', 'T')),
                            rows.getString("bio"),
                            rows.getString("department")
                    ));
                }
            }
        }
        return users;
    }

    public boolean updateRole(int userId, Role role) throws SQLException {
        if (userId <= 0 || role == null) {
            return false;
        }

        String sql = "UPDATE users SET role = ? WHERE user_id = ?";
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, role.name());
            statement.setInt(2, userId);
            return statement.executeUpdate() == 1;
        }
    }

    public boolean updateProfile(int userId, String displayName, String bio, String department,
                                 String newPasswordHash) throws SQLException {
        if (userId <= 0 || displayName == null || displayName.isBlank()
                || displayName.strip().length() > 100 || bio == null || bio.strip().length() > 500
                || !User.DEPARTMENTS.contains(department)
                || newPasswordHash != null
                && (newPasswordHash.isBlank() || newPasswordHash.length() > 255)) {
            return false;
        }

        String sql = newPasswordHash == null
                ? """
                  UPDATE users
                  SET full_name = ?, bio = ?, department = ?
                  WHERE user_id = ?
                  """
                : """
                  UPDATE users
                  SET full_name = ?, bio = ?, department = ?, password_hash = ?
                  WHERE user_id = ?
                  """;
        try (Connection connection = DatabaseConnection.connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, displayName.strip());
            statement.setString(2, bio.strip());
            statement.setString(3, department);
            if (newPasswordHash == null) {
                statement.setInt(4, userId);
            } else {
                statement.setString(4, newPasswordHash);
                statement.setInt(5, userId);
            }
            return statement.executeUpdate() == 1;
        }
    }
}
