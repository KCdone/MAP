package gui;

import javafx.scene.control.Alert;

/**
 * Shows error messages to the user, without a stack trace.
 */
public class MessageAlert {
    private MessageAlert() {
    }

    /**
     * @param message the message to show in an error dialog
     */
    public static void show(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
