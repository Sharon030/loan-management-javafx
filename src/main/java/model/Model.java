package model;

import java.sql.SQLException;

import dao.UserDao;
import dao.UserDaoImpl;
import dao.LoanDao;
import dao.LoanDaoImpl;

public class Model {

    private UserDao userDao;
    private LoanDao loanDao;
    private User currentUser;

    public Model() {
        userDao = new UserDaoImpl();
        loanDao = new LoanDaoImpl();
    }

    public void setup() throws SQLException {
        userDao.setup();
        loanDao.setup();
    }

    public UserDao getUserDao() {
        return userDao;
    }

    public LoanDao getLoanDao() {
        return loanDao;
    }

    public User getCurrentUser() {
        return this.currentUser;
    }

    public void setCurrentUser(User user) {
        currentUser = user;
    }
}