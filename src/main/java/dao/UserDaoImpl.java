package dao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import model.User;

public class UserDaoImpl implements UserDao {

    private static final String TABLE_NAME = "users";

    @Override
    public void setup() throws SQLException {

        try (Connection connection = Database.getConnection()) {

            connection.setAutoCommit(false);

            try {

                if (!tableExists(connection)) {

                    createUsersTable(connection, TABLE_NAME);

                } 
                
                else if (!hasCorrectUserId(connection)) {

                    migrateUsersTable(connection);

                } 
                
                else {

                    addColumnIfMissing(connection, "firstName", "TEXT NOT NULL DEFAULT ''");

                    addColumnIfMissing(connection, "lastName", "TEXT NOT NULL DEFAULT ''");
                }

                connection.commit();

            } 
            
            catch (SQLException e) {

                connection.rollback();
                throw e;

            } 
            
            finally {

                connection.setAutoCommit(true);
            }
        }
    }

    private boolean tableExists(Connection connection)
            throws SQLException {

        String sql = "SELECT name FROM sqlite_master " + "WHERE type = 'table' AND name = ?";

        try (PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, TABLE_NAME);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean hasCorrectUserId(Connection connection) throws SQLException {

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(users)")) {

            while (rs.next()) {

                if ("userId".equalsIgnoreCase(
                        rs.getString("name"))) {

                    return rs.getInt("pk") == 1 && "INTEGER".equalsIgnoreCase(rs.getString("type"));
                }
            }
        }

        return false;
    }

    private void createUsersTable(Connection connection, String tableName) throws SQLException {

        String sql = "CREATE TABLE " + tableName + " ("
                + "userId INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "username TEXT NOT NULL COLLATE NOCASE UNIQUE, "
                + "password TEXT NOT NULL, "
                + "firstName TEXT NOT NULL DEFAULT '', "
                + "lastName TEXT NOT NULL DEFAULT ''"
                + ")";

        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate(sql);
        }
    }

    private void migrateUsersTable(Connection connection) throws SQLException {

        Set<String> columns = new HashSet<>();

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(users)")) {

            while (rs.next()) {
                columns.add(rs.getString("name").toLowerCase());
            }
        }

        if (!columns.contains("username") || !columns.contains("password")) {

            throw new SQLException("Cannot migrate users: username or password " + "column is missing.");
        }

        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("DROP TABLE IF EXISTS users_new");
        }

        createUsersTable(connection, "users_new");

        String firstNameExpression =
                columns.contains("firstname") ? "firstName" : "''";

        String lastNameExpression =
                columns.contains("lastname") ? "lastName" : "''";

        String copySql = "INSERT INTO users_new "
                + "(username, password, firstName, lastName) "
                + "SELECT username, password, "
                + firstNameExpression + ", "
                + lastNameExpression
                + " FROM users";

        try (Statement stmt = connection.createStatement()) {

            stmt.executeUpdate(copySql);
            stmt.executeUpdate("DROP TABLE users");
            stmt.executeUpdate("ALTER TABLE users_new RENAME TO users");
        }
    }

    private void addColumnIfMissing(Connection connection, String columnName, String columnDefinition) throws SQLException {

        boolean exists = false;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(users)")) {

            while (rs.next()) {

                if (columnName.equalsIgnoreCase(
                        rs.getString("name"))) {
                    exists = true;
                    break;
                }
            }
        }

        if (!exists) {

            try (Statement stmt = connection.createStatement()) {

                stmt.executeUpdate("ALTER TABLE users ADD COLUMN " + columnName + " " + columnDefinition);
            }
        }
    }

    @Override
    public User getUser(String username, String password) throws SQLException {

        String sql = "SELECT userId, username, password, "
                + "firstName, lastName "
                + "FROM users "
                + "WHERE username = ? COLLATE NOCASE "
                + "AND password = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, username.trim());
            stmt.setString(2, password);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {

                    User user = new User();
                    user.setUserId(rs.getInt("userId"));
                    user.setUsername(rs.getString("username"));
                    user.setPassword(rs.getString("password"));
                    user.setFirstName(rs.getString("firstName"));
                    user.setLastName(rs.getString("lastName"));

                    return user;
                }
            }
        }

        return null;
    }

    @Override
    public User createUser(String username, String password, String firstName, String lastName) throws SQLException {

        if (username == null || password == null || firstName == null || lastName == null) {

            return null;
        }

        username = username.trim();
        firstName = firstName.trim();
        lastName = lastName.trim();

        if (username.isEmpty() || password.isEmpty() || firstName.isEmpty() || lastName.isEmpty()) {

            return null;
        }

        if (!username.matches("[A-Za-z0-9_]{3,20}")) {
            return null;
        }

        if (firstName.length() > 50 || lastName.length() > 50) {

            return null;
        }

        String sql = "INSERT INTO users "
                + "(username, password, firstName, lastName) "
                + "VALUES (?, ?, ?, ?)";

        try (Connection connection = Database.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setString(3, firstName);
            stmt.setString(4, lastName);

            if (stmt.executeUpdate() == 1) {
                return getUser(username, password);
            }

            return null;

        } 
        
        catch (SQLException e) {

            if (e.getErrorCode() == 19) {
                return null;
            }

            throw e;
        }
    }

    // Update the logged-in user's first and last names.
    @Override
    public boolean updateProfile(
            int userId,
            String firstName,
            String lastName) throws SQLException {

        if (firstName == null || lastName == null) {
            return false;
        }

        firstName = firstName.trim();
        lastName = lastName.trim();

        if (firstName.isEmpty() || lastName.isEmpty() || firstName.length() > 50 || lastName.length() > 50) {

            return false;
        }

        String sql = "UPDATE users "
                + "SET firstName = ?, lastName = ? "
                + "WHERE userId = ?";

        try (Connection connection = Database.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, firstName);
            stmt.setString(2, lastName);
            stmt.setInt(3, userId);

            return stmt.executeUpdate() == 1;
        }
    }
}