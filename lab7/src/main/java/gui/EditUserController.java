package gui;

import domain.User;
import exceptions.SocialNetworkException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import service.NetworkService;

/**
 * Controller of the add/edit user window. Receives the selected user (null means "add"),
 * same role as EditMessageTaskController in the seminar project.
 */
public class EditUserController {
    @FXML
    private TextField usernameField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;
    @FXML
    private TextField emailField;

    private NetworkService service;
    private User user;

    /**
     * @param service the service used to save the user
     */
    public void setService(NetworkService service) {
        this.service = service;
    }

    /**
     * @param user the user to edit, or null to add a new user
     */
    public void setUser(User user) {
        this.user = user;
        if (user != null) {
            usernameField.setText(user.getUsername());
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
            emailField.setText(user.getEmail());
        }
    }

    @FXML
    private void onSave() {
        try {
            if (user == null) {
                service.addUser(usernameField.getText(), firstNameField.getText(),
                        lastNameField.getText(), emailField.getText());
            } else {
                service.updateUser(user.getId(), usernameField.getText(), firstNameField.getText(),
                        lastNameField.getText(), emailField.getText());
            }
            close();
        } catch (SocialNetworkException | IllegalArgumentException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) usernameField.getScene().getWindow()).close();
    }
}
