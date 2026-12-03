package dao;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import model.Loan;

public class LoanDaoImpl implements LoanDao {

    private static final String TABLE_NAME = "loans";

    @Override
    public void setup() throws SQLException {

        try (Connection connection = Database.getConnection()) {

            boolean originalAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);

            try {

                if (!tableExists(connection, TABLE_NAME)) {

                    createLoansTable(connection, TABLE_NAME);

                } 
                
                else {

                    Set<String> columns = getColumns(connection, TABLE_NAME);

                    if (!columns.contains("userid")) {

                        migrateLegacyLoans(connection, columns);

                    } 
                    
                    else {

                        validateCurrentSchema(columns);
                    }
                }

                connection.commit();

            } 
            
            catch (SQLException e) {

                connection.rollback();
                throw e;

            } 
            
            finally {

                connection.setAutoCommit(originalAutoCommit);
            }
        }
    }

    private boolean tableExists(Connection connection,String tableName) throws SQLException {

        String sql = "SELECT name FROM sqlite_master " + "WHERE type = 'table' AND name = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, tableName);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next();
            }
        }
    }

    private Set<String> getColumns(Connection connection,String tableName) throws SQLException {

        Set<String> columns = new HashSet<>();

        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery( "PRAGMA table_info(" + tableName + ")")) {

            while (resultSet.next()) {

                columns.add(resultSet.getString("name").toLowerCase());
            }
        }

        return columns;
    }

    private void validateCurrentSchema(Set<String> columns)
            throws SQLException {

        String[] requiredColumns = {"loanid","itemcode","itemname","borrowername","category","loandate","duedate","returndate","note","userid"};

        for (String column : requiredColumns) {

            if (!columns.contains(column)) {
            	throw new SQLException("The loans table is missing column: "+ column + ". The existing database was not modified.");
            }
        }
    }

    private void createLoansTable(
            Connection connection,
            String tableName) throws SQLException {

        String sql = "CREATE TABLE " + tableName + " (" + "loanId INTEGER PRIMARY KEY AUTOINCREMENT, " + "itemCode TEXT NOT NULL, "
                + "itemName TEXT NOT NULL, " + "borrowerName TEXT NOT NULL, " + "category TEXT NOT NULL, "
                + "loanDate TEXT NOT NULL, " + "dueDate TEXT NOT NULL, " + "returnDate TEXT, "
                + "note TEXT, " + "userId INTEGER NOT NULL, " + "FOREIGN KEY (userId) REFERENCES users(userId)" + ")";

        try (Statement statement = connection.createStatement()) {

            statement.executeUpdate(sql);
        }
    }

    private void migrateLegacyLoans(
            Connection connection,
            Set<String> columns) throws SQLException {


        String[] requiredLegacyColumns = {"loanid", "borrowername", "itemname", "loandate", "duedate", "username"};

        for (String column : requiredLegacyColumns) {

            if (!columns.contains(column)) {

                throw new SQLException("Cannot safely migrate the legacy loans table. " + "Missing column: " + column
                        + ". The original table has been preserved.");
            }
        }

        try (Statement statement = connection.createStatement()) {

            statement.executeUpdate("DROP TABLE IF EXISTS loans_new");
            createLoansTable(connection, "loans_new");

            String categoryExpression = columns.contains("category") ? "l.category": "'Other'";

            String noteExpression = columns.contains("note") ? "l.note": "NULL";

            String returnDateExpression = columns.contains("returndate") ? "l.returnDate" : "NULL";

            String copySql =
                    "INSERT INTO loans_new "
                    + "(loanId, itemCode, itemName, borrowerName, "
                    + "category, loanDate, dueDate, returnDate, "
                    + "note, userId) "
                    + "SELECT l.loanId, "
                    + "'LEGACY-' || l.loanId, "
                    + "l.itemName, "
                    + "l.borrowerName, "
                    + categoryExpression + ", "
                    + "l.loanDate, "
                    + "l.dueDate, "
                    + returnDateExpression + ", "
                    + noteExpression + ", "
                    + "u.userId "
                    + "FROM loans l "
                    + "JOIN users u "
                    + "ON u.username = l.username COLLATE NOCASE";

            statement.executeUpdate(copySql);

            // Verifying that every original loan was copied.
            String countSql = "SELECT " + "(SELECT COUNT(*) FROM loans) AS oldCount, " + "(SELECT COUNT(*) FROM loans_new) AS newCount";

            try (ResultSet resultSet = statement.executeQuery(countSql)) {

                if (!resultSet.next() || resultSet.getInt("oldCount") != resultSet.getInt("newCount")) {

                    throw new SQLException("Loan migration was incomplete. " + "The original loans table was preserved.");
                }
            }

            // Replace the old table only after successful verification.
            statement.executeUpdate("DROP TABLE loans");

            statement.executeUpdate( "ALTER TABLE loans_new RENAME TO loan");
        }
    }

    /*
     * Adds a loan only if the same user does not already have an active loan with the same item code
     * Returns false when a duplicate active item code exists.
     */
    @Override
    public boolean addLoan(Loan loan) throws SQLException {

        String itemCode = normalizeItemCode(loan.getItemCode());

        validateItemCode(itemCode);

        try (Connection connection = Database.getConnection()) {

            String checkSql =
                    "SELECT COUNT(*) FROM loans "
                    + "WHERE userId = ? "
                    + "AND UPPER(TRIM(itemCode)) = ? "
                    + "AND returnDate IS NULL";

            try (PreparedStatement checkStatement = connection.prepareStatement(checkSql)) {

                checkStatement.setInt(1, loan.getUserId());
                checkStatement.setString(2, itemCode);

                try (ResultSet resultSet = checkStatement.executeQuery()) {

                    if (resultSet.next() && resultSet.getInt(1) > 0) {

                        return false;
                    }
                }
            }

            String insertSql =
                    "INSERT INTO loans "
                    + "(itemCode, itemName, borrowerName, category, "
                    + "loanDate, dueDate, returnDate, note, userId) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

            try (PreparedStatement statement = connection.prepareStatement(insertSql)) {

                statement.setString(1, itemCode);
                statement.setString(2, loan.getItemName());
                statement.setString(3, loan.getBorrowerName());
                statement.setString(4, loan.getCategory());
                statement.setString(5, loan.getLoanDate());
                statement.setString(6, loan.getDueDate());
                statement.setString(7, loan.getReturnDate());
                statement.setString(8, loan.getNote());
                statement.setInt(9, loan.getUserId());

                return statement.executeUpdate() == 1;
            }
        }
    }

    @Override
    public List<Loan> getLoans(String username) throws SQLException {

        List<Loan> loans = new ArrayList<>();

        String sql =
                "SELECT l.* FROM loans l "
                + "JOIN users u ON l.userId = u.userId "
                + "WHERE u.username = ? COLLATE NOCASE "
                + "ORDER BY l.loanId";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    loans.add(mapLoan(resultSet));
                }
            }
        }

        return loans;
    }

    /*
     * Updates an active loan belonging to a specified user.
     * Rejects an item code already used by another active loan belonging to that user.
     */
    @Override
    public boolean updateLoan(Loan loan, String username) throws SQLException {

        String itemCode = normalizeItemCode(loan.getItemCode());
        validateItemCode(itemCode);

        try (Connection connection = Database.getConnection()) {

            int userId;

            // Find the user's ID.
            String userSql =
                    "SELECT userId FROM users "
                    + "WHERE username = ? COLLATE NOCASE";

            try (PreparedStatement userStatement = connection.prepareStatement(userSql)) {

                userStatement.setString(1, username);

                try (ResultSet resultSet = userStatement.executeQuery()) {

                    if (!resultSet.next()) {

                        return false;
                    }

                    userId = resultSet.getInt("userId");
                }
            }

            // Check for a duplicate active item code.
            String checkSql =
                    "SELECT COUNT(*) FROM loans "
                    + "WHERE userId = ? "
                    + "AND UPPER(TRIM(itemCode)) = ? "
                    + "AND returnDate IS NULL "
                    + "AND loanId <> ?";

            try (PreparedStatement checkStatement =
                         connection.prepareStatement(checkSql)) {

                checkStatement.setInt(1, userId);
                checkStatement.setString(2, itemCode);
                checkStatement.setInt(3, loan.getLoanId());

                try (ResultSet resultSet = checkStatement.executeQuery()) {

                    if (resultSet.next() && resultSet.getInt(1) > 0) {

                        return false;
                    }
                }
            }

            // Update only an active loan owned by this user.
            String updateSql =
                    "UPDATE loans "
                    + "SET itemCode = ?, itemName = ?, borrowerName = ?, "
                    + "category = ?, dueDate = ?, note = ? "
                    + "WHERE loanId = ? "
                    + "AND userId = ? "
                    + "AND returnDate IS NULL";

            try (PreparedStatement statement =
                         connection.prepareStatement(updateSql)) {

                statement.setString(1, itemCode);
                statement.setString(2, loan.getItemName());
                statement.setString(3, loan.getBorrowerName());
                statement.setString(4, loan.getCategory());
                statement.setString(5, loan.getDueDate());
                statement.setString(6, loan.getNote());
                statement.setInt(7, loan.getLoanId());
                statement.setInt(8, userId);

                return statement.executeUpdate() == 1;
            }
        }
    }

    /*
     * Marks a loan as returned.
     * Only the owner can return it, and a loan can be returned once.
     */
    @Override
    public boolean returnLoan(
            int loanId,
            String username,
            String returnDate) throws SQLException {

        String sql =
                "UPDATE loans SET returnDate = ? "
                + "WHERE loanId = ? "
                + "AND userId = ("
                + "SELECT userId FROM users WHERE username = ? COLLATE NOCASE"
                + ") "
                + "AND returnDate IS NULL";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, returnDate);
            statement.setInt(2, loanId);
            statement.setString(3, username);

            return statement.executeUpdate() == 1;
        }
    }

    /*
     * Deletes active loans only.
     * Returned loans remain in the database as history.
     */
    @Override
    public boolean deleteLoan(int loanId, String username)
            throws SQLException {

        String sql =
                "DELETE FROM loans "
                + "WHERE loanId = ? "
                + "AND userId = ("
                + "SELECT userId FROM users WHERE username = ? COLLATE NOCASE"
                + ") "
                + "AND returnDate IS NULL";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, loanId);
            statement.setString(2, username);

            return statement.executeUpdate() == 1;
        }
    }

    private String normalizeItemCode(String itemCode) {

        if (itemCode == null) {
            return "";
        }

        return itemCode.trim().toUpperCase();
    }

    private void validateItemCode(String itemCode)
            throws SQLException {

        if (!itemCode.matches("[A-Z0-9-]{1,20}")) {

            throw new SQLException(
                    "Item code must contain 1-20 English letters, "
                    + "digits, or hyphens."
            );
        }
    }

    private Loan mapLoan(ResultSet resultSet) throws SQLException {

        Loan loan = new Loan();

        loan.setLoanId(resultSet.getInt("loanId"));
        loan.setItemCode(resultSet.getString("itemCode"));
        loan.setItemName(resultSet.getString("itemName"));
        loan.setBorrowerName(resultSet.getString("borrowerName"));
        loan.setCategory(resultSet.getString("category"));
        loan.setLoanDate(resultSet.getString("loanDate"));
        loan.setDueDate(resultSet.getString("dueDate"));
        loan.setReturnDate(resultSet.getString("returnDate"));
        loan.setNote(resultSet.getString("note"));
        loan.setUserId(resultSet.getInt("userId"));

        return loan;
    }
}