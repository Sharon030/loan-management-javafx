import controller.LoginController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import model.Model;
public class Main extends Application {

    @Override
    public void start(Stage stage) {

        try {
            // Initialize the database through the Model
            Model model = new Model();
            model.setup();

            // Load the login screen
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/LoginView.fxml"));
            loader.setController(new LoginController(stage, model));
            GridPane root = loader.load();

            stage.setTitle("LoanDesk - Login");
            stage.setScene(new Scene(root));
            stage.setMinWidth(450);
            stage.setMinHeight(300);
            stage.show();

        }
        
        catch (Exception e) {

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("LoanDesk startup error");
            alert.setHeaderText("The application could not start");
            alert.setContentText(e.getMessage());
            alert.showAndWait();

            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}