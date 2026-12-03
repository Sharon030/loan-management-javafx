package controller;
import java.io.IOException;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextField;
import javafx.geometry.Insets;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import model.Model;
import model.User;

public class HomeController {

    private Model model;
    private Stage stage;
    private Stage parentStage;
    private ManageLoansController manageLoansController;

    @FXML
    private MenuItem viewProfile;

    @FXML
    private MenuItem updateProfile;

    @FXML
    private MenuItem manageLoans;

    @FXML
    private MenuItem logout;

    @FXML
    private Label welcomeLabel;

    public HomeController(Stage parentStage, Model model) {
        this.stage = new Stage();
        this.parentStage = parentStage;
        this.model = model;
    }

    @FXML
    public void initialize() {

        viewProfile.setOnAction(event -> handleViewProfile());
        updateProfile.setOnAction(event -> handleUpdateProfile());
        manageLoans.setOnAction(event -> handleManageLoans());
        logout.setOnAction(event -> handleLogout());
        updateWelcomeMessage();
    }

    public void showStage(Pane root) {

        Scene scene = new Scene(root, 544, 450);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setTitle("LoanDesk - Home");
        stage.show();
    }

    // WELCOME MESSAGE
    private void updateWelcomeMessage() {

        User user = model.getCurrentUser();

        if (user == null || welcomeLabel == null) {
            return;
        }

        String firstName = user.getFirstName();
        String lastName = user.getLastName();

        if (firstName != null && !firstName.isBlank() && lastName != null && !lastName.isBlank()) {

            welcomeLabel.setText("Welcome to LoanDesk, "+ firstName + " " + lastName + "!");

        } 
        
        else {

            welcomeLabel.setText("Welcome to LoanDesk, "+ user.getUsername() + "!");
        }
    }

    // VIEW PROFILE
    @FXML
    private void handleViewProfile() {

        User user = model.getCurrentUser();

        if (user == null) {
            showMessage( Alert.AlertType.ERROR,"Profile Error","No user is currently logged in." );
            return;
        }

        String firstName = user.getFirstName();
        String lastName = user.getLastName();

        if (firstName == null || firstName.isBlank()) {
            firstName = "Not set";
        }

        if (lastName == null || lastName.isBlank()) {
            lastName = "Not set";
        }

        showMessage(Alert.AlertType.INFORMATION,
                "My Profile","Username: " + user.getUsername() + "\nFirst name: " + firstName+ "\nLast name: " + lastName );
    }

    // EDIT PROFILE

    @FXML
    private void handleUpdateProfile() {

        User user = model.getCurrentUser();

        if (user == null) {
            showMessage(Alert.AlertType.ERROR,"Profile Error","No user is currently logged in.");
            return;
        }

        TextField firstNameField = new TextField(user.getFirstName());
        TextField lastNameField = new TextField(user.getLastName());
        GridPane grid = new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(15));
        grid.add(new Label("First name:"), 0, 0);
        grid.add(firstNameField, 1, 0);
        grid.add(new Label("Last name:"), 0, 1);
        grid.add(lastNameField, 1, 1);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Profile");
        dialog.setHeaderText("Update your personal details.");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);
        dialog.getDialogPane().setContent(grid);
        dialog.showAndWait().ifPresent(response -> {

            if (response != ButtonType.OK) {
                return;
            }

            String firstName = firstNameField.getText().trim();

            String lastName = lastNameField.getText().trim();

            // Validate the first and last names.
            if (firstName.isEmpty() || lastName.isEmpty()) {

                showMessage( Alert.AlertType.WARNING, "Invalid Details", "First name and last name cannot be empty.");
                return;
            }

            if (firstName.length() > 50 || lastName.length() > 50) {

                showMessage( Alert.AlertType.WARNING, "Invalid Details", "First name and last name must each "
                        + "contain no more than 50 characters.");

                return;
            }

            try {

                boolean updated = model.getUserDao().updateProfile( user.getUserId(), firstName, lastName);

                if (updated) {

                    // Update the currently logged-in user.
                    user.setFirstName(firstName);
                    user.setLastName(lastName);

                    // Refresh the welcome message immediately.
                    updateWelcomeMessage();
                    showMessage(Alert.AlertType.INFORMATION,
                            "Profile Updated", "Your profile has been updated successfully.");

                } 
                
                else {

                    showMessage( Alert.AlertType.WARNING, "Update Failed", "Your profile could not be updated."
                    );
                }

            } 
            
            catch (SQLException e) {

                e.printStackTrace();

                showMessage( Alert.AlertType.ERROR, "Database Error", "Could not update your profile:\n"
                        + e.getMessage()
                );
            }
        });
    }

    // MANAGE LOANS

    @FXML
    private void handleManageLoans() {

        try {

            manageLoansController = new ManageLoansController(stage, model);
            manageLoansController.showStage();

        } 
        
        catch (Exception e) {

            e.printStackTrace();

            showMessage( Alert.AlertType.ERROR, "Loans Error", "Could not open Manage Loans:\n"
                    + e.getMessage()
            );
        }
    }

    // LOGOUT

    @FXML
    private void handleLogout() {

        try {

            // Close the Manage Loans window if it is open.
            if (manageLoansController != null) {
                manageLoansController.closeStage();
                manageLoansController = null;
            }

            // Clear the current user session.
            model.setCurrentUser(null);

            // Close the home window.
            stage.close();

            // Open a fresh login window.
            Stage loginStage = new Stage();
            FXMLLoader loader = new FXMLLoader( getClass().getResource("/view/LoginView.fxml"));

            LoginController loginController = new LoginController(loginStage, model);
            loader.setController(loginController);
            Pane root = loader.load();
            loginController.showStage(root);

        } 
        
        catch (IOException e) {

            e.printStackTrace();

            showMessage( Alert.AlertType.ERROR, "Logout Error", "Could not return to the login screen:\n"
                    + e.getMessage()
            );
        }
    }

    // ALERT HELPER

    private void showMessage( Alert.AlertType type, String title, String message) {

        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
