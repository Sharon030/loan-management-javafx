package controller;
import java.io.IOException;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import model.Model;
import model.User;

public class LoginController {

    @FXML
    private TextField name;

    @FXML
    private PasswordField password;

    @FXML
    private Label message;

    @FXML
    private Button login;

    @FXML
    private Button signup;

    private Model model;
    private Stage stage;

    public LoginController(Stage stage, Model model) {
        this.stage = stage;
        this.model = model;
    }

    @FXML
    public void initialize() {

        // Login button
        login.setOnAction(event -> {

            String username = name.getText().trim();
            String userPassword = password.getText();

            if (!username.isEmpty() && !userPassword.isEmpty()) {

                try {
                    User user = model.getUserDao().getUser( username, userPassword);

                    if (user != null) {

                        // Save the currently logged-in user
                        model.setCurrentUser(user);

                        try {
                            // Load the home screen
                            FXMLLoader loader = new FXMLLoader( getClass().getResource( "/view/HomeView.fxml")
                            );

                            HomeController homeController = new HomeController(stage, model);
                            loader.setController(homeController);
                            VBox root = loader.load();
                            homeController.showStage(root);

                            // Close login window after opening home
                            stage.close();

                        } 
                        
                        catch (IOException e) {
                            message.setText( "Unable to open home screen: " + e.getMessage());
                            message.setTextFill(Color.RED);
                        }

                    } 
                    
                    else {
                        message.setText("Wrong username or password");
                        message.setTextFill(Color.RED);
                    }

                } 
                
                catch (SQLException e) {
                    message.setText( "Database error: " + e.getMessage());
                    message.setTextFill(Color.RED);
                }

            } 
            
            else {
                message.setText("Empty username or password");
                message.setTextFill(Color.RED);
            }

            name.clear();
            password.clear();
        });

        // Signup button
        signup.setOnAction(event -> {

            try {
                FXMLLoader loader = new FXMLLoader( getClass().getResource( "/view/SignupView.fxml"));

                SignupController signupController = new SignupController(stage, model);
                loader.setController(signupController);
                VBox root = loader.load();
                signupController.showStage(root);
                message.setText("");
                name.clear();
                password.clear();

                // The signup controller retains the parent stage
                stage.close();

            } catch (IOException e) {
                message.setText( "Unable to open signup screen: " + e.getMessage());
                message.setTextFill(Color.RED);
            }
        });
    }

    public void showStage(Pane root) {

        Scene scene = new Scene(root, 500, 300);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.setTitle("Welcome");
        stage.show();
    }
}