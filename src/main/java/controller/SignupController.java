package controller;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import model.Model;
import model.User;

public class SignupController {

    @FXML
    private TextField firstName;

    @FXML
    private TextField lastName;

    @FXML
    private TextField username;

    @FXML
    private PasswordField password;

    @FXML
    private Button createUser;

    @FXML
    private Button close;

    @FXML
    private Label status;

    private Stage stage;
    private Stage parentStage;
    private Model model;

    public SignupController(Stage parentStage, Model model) {
        this.stage = new Stage();
        this.parentStage = parentStage;
        this.model = model;
    }

    @FXML
    public void initialize() {

        createUser.setOnAction(event -> 
        {
            String first = firstName.getText().trim();
            String last = lastName.getText().trim();
            String user = username.getText().trim();
            String pass = password.getText();

            // Checking the required fields
            if (first.isEmpty() || last.isEmpty() || user.isEmpty() || pass.isEmpty()) {

                showStatus( "Please complete all fields.", Color.RED);
                return;
            }

            // Validating the name lengths
            if (first.length() > 50 || last.length() > 50) {
                showStatus( "First and last names must be 1–50 characters.", Color.RED);
                return;
            }

            // Validating username
            if (user.length() < 3 || user.length() > 20 || !user.matches("[A-Za-z0-9_]+")) {

                showStatus( "Username must contain 3–20 letters, numbers " + "or underscores.", Color.RED);
                return;
            }

            // Validating the password format
            if (!pass.matches("(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])"+ "(?=.*[!@#$%^&*?._-])"+ "[A-Za-z0-9!@#$%^&*?._-]{8,}")) {

                showStatus("Password must be at least 8 characters and " + "include uppercase, lowercase, a digit " + "and an allowed symbol. Do not use spaces.", Color.RED);
                return;
            }

            try {

                User createdUser = model.getUserDao().createUser(user, pass, first, last);

                if (createdUser != null) {

                    showStatus("Account created successfully for " + createdUser.getUsername() + ". You can now log in.",
                            Color.GREEN);
                    firstName.clear();
                    lastName.clear();
                    username.clear();
                    password.clear();

                } 
                
                else {
                    showStatus("Unable to create account. " + "The username may already exist.",Color.RED);
                }

            } 
            
            catch (SQLException e) {

                showStatus("Database error: " + e.getMessage(), Color.RED);
                e.printStackTrace();
            }
        });

        close.setOnAction(event -> 
        {
            stage.close();
            parentStage.show();
        });
    }

    private void showStatus(String text, Color color) {
        status.setText(text);
        status.setTextFill(color);
    }

    public void showStage(Pane root) {
        Scene scene = new Scene(root, 400, 420);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setTitle("LoanDesk - Sign Up");
        stage.show();
    }
}