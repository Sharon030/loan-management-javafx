package dao;
import java.sql.SQLException;
import java.util.List;

import model.Loan;

public interface LoanDao {

    void setup() throws SQLException;
    boolean addLoan(Loan loan) throws SQLException;
    List<Loan> getLoans(String username) throws SQLException;
    boolean updateLoan(Loan loan, String username) throws SQLException;
    
    boolean returnLoan(int loanId, String username, String returnDate)
            throws SQLException;

    boolean deleteLoan(int loanId, String username) throws SQLException;
}