# Item Loan Management Desktop App

A multi-user JavaFX desktop application for tracking items lent to other people, with data stored in an SQLite database.

## Features

- Sign up and log in, with input validation
- Dashboard with profile editing
- Create, edit, return and delete loans
- Duplicate outstanding-loan prevention
- Automatic loan status tracking (for example, overdue or returned)
- Each user sees only their own loans
- Export loans to a text file
- Database created and set up automatically on first run

## Tech

Java · JavaFX / FXML · SQLite · JDBC (prepared statements) · MVC and DAO design patterns

## Project structure

```
src/main/java/
  Main.java          Application entry point
  model/             User, Loan and Model classes
  dao/               Database access (UserDao, LoanDao and implementations)
  controller/        JavaFX controllers for each screen
src/main/resources/view/
  *.fxml             Login, Signup, Home and Manage Loans screens
```

## How to run

1. Install JDK and the JavaFX SDK.
2. Download the [SQLite JDBC driver](https://github.com/xerial/sqlite-jdbc) and the SLF4J API JAR, and add both to the project build path.
3. Import the project into Eclipse (or another IDE) and set up the JavaFX library path.
4. Run `Main.java`. The SQLite database file `application.db` is created automatically.

## Known limitations and next steps

- Passwords are stored as plain text. The next step is salted password hashing.
- Tested manually. Automated JUnit tests are a planned improvement.

---

Built for the Advanced Programming course in the Master of Information Technology at RMIT University (2026).
