package gui;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller of the login window. Stays open after a successful login, so several users
 * can log in one after another, each in his own window.
 */
public class LoginController {
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;

    private AppContext context;

    /**
     * @param context the services shared by every window of the application
     */
    public void setContext(AppContext context) {
        this.context = context;
    }

    @FXML
    private void onLogin() {
        try {
            User user = context.authService().login(usernameField.getText(), passwordField.getText());
            openUserWindow(user);
            errorLabel.setText("");
            usernameField.clear();
            passwordField.clear();
        } catch (SocialNetworkException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    private void openUserWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/user-window.fxml"));
            Parent root = loader.load();
            UserWindowController controller = loader.getController();
            controller.setContext(context, user);
            Stage stage = new Stage();
            stage.setTitle(user.getUsername());
            stage.setScene(new Scene(root));
            stage.setOnCloseRequest(event -> controller.onWindowClosing());
            stage.show();
        } catch (IOException e) {
            errorLabel.setText("Cannot open the user window: " + e.getMessage());
        }
    }
}
