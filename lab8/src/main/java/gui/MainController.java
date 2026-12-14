package gui;

import domain.CererePrietenie;
import domain.User;
import exceptions.SocialNetworkException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import service.NetworkService;
import service.RaportService;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.io.IOException;
import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Controller of the main window: paged users table (CRUD), paged friends of the selected
 * user, sending a friend request and answering the pending requests received by the
 * selected user. Reloads everything through update() whenever the service notifies a change.
 */
public class MainController implements Observer {
    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, Long> idColumn;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private TableColumn<User, String> emailColumn;
    @FXML
    private Label usersPageLabel;
    @FXML
    private ListView<String> friendsListView;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private ComboBox<User> targetUserComboBox;
    @FXML
    private VBox requestsBox;

    private NetworkService service;
    private RaportService raportService;
    private int usersPageNumber = 0;
    private int friendsPageNumber = 0;

    /**
     * @param service the service providing the data shown in this window
     */
    public void setService(NetworkService service) {
        this.service = service;
        service.addObserver(this);

        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        emailColumn.setCellValueFactory(new PropertyValueFactory<>("email"));
        usersTable.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            friendsPageNumber = 0;
            refreshSelectedUserPanels();
        });

        update();
    }

    /**
     * @param raportService the service used to compute the reports (R1-R4)
     */
    public void setRaportService(RaportService raportService) {
        this.raportService = raportService;
    }

    /**
     * Reloads the users page, the target-user list and the friends/requests of the
     * selected user; called once at startup and after every change notified by the service.
     */
    @Override
    public void update() {
        refreshUsersPage();
        refreshTargetUserComboBox();
        refreshSelectedUserPanels();
    }

    private void refreshUsersPage() {
        Page<User> page = service.getUsersOnPage(new Pageable(usersPageNumber, service.getPageSize()));
        usersTable.setItems(FXCollections.observableArrayList(page.getElementsOnPage()));
        usersPageLabel.setText("Page " + (usersPageNumber + 1) + " of " + totalPages(page));
    }

    private int totalPages(Page<?> page) {
        return (int) Math.max(1, (page.getTotalNumberOfElements() + service.getPageSize() - 1) / service.getPageSize());
    }

    @FXML
    private void onPreviousUsersPage() {
        usersPageNumber = Math.max(0, usersPageNumber - 1);
        refreshUsersPage();
    }

    @FXML
    private void onNextUsersPage() {
        usersPageNumber++;
        refreshUsersPage();
    }

    @FXML
    private void onAddUser() {
        openEditWindow(null);
    }

    @FXML
    private void onEditUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.show("Select a user to edit.");
            return;
        }
        openEditWindow(selected);
    }

    @FXML
    private void onDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.show("Select a user to delete.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete user " + selected.getUsername() + "?");
        confirmation.showAndWait()
                .filter(button -> button == ButtonType.OK)
                .ifPresent(button -> {
                    try {
                        service.removeUser(selected.getId());
                    } catch (SocialNetworkException e) {
                        MessageAlert.show(e.getMessage());
                    }
                });
    }

    @FXML
    private void onShowReports() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.show("Select a user to see his reports.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/reports.fxml"));
            Parent root = loader.load();
            ReportsController controller = loader.getController();
            controller.setRaportService(raportService);
            controller.setCurrentUser(selected);
            Stage stage = new Stage();
            stage.setTitle("Reports - " + selected.getUsername());
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            MessageAlert.show("Cannot open the reports window: " + e.getMessage());
        }
    }

    private void openEditWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/edit-user.fxml"));
            Parent root = loader.load();
            EditUserController controller = loader.getController();
            controller.setService(service);
            controller.setUser(user);
            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle(user == null ? "Add user" : "Edit user");
            stage.setScene(new Scene(root));
            stage.showAndWait();
        } catch (IOException e) {
            MessageAlert.show("Cannot open the edit window: " + e.getMessage());
        }
    }

    private void refreshTargetUserComboBox() {
        List<User> all = StreamSupport.stream(service.getAllUsers().spliterator(), false).toList();
        User previous = targetUserComboBox.getValue();
        targetUserComboBox.setItems(FXCollections.observableArrayList(all));
        if (previous != null && all.stream().anyMatch(u -> u.getId().equals(previous.getId()))) {
            targetUserComboBox.setValue(previous);
        }
    }

    @FXML
    private void onSendFriendRequest() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        User target = targetUserComboBox.getValue();
        if (selected == null) {
            MessageAlert.show("Select a user in the table first (the sender).");
            return;
        }
        if (target == null) {
            MessageAlert.show("Choose a user to send the request to.");
            return;
        }
        try {
            service.sendFriendRequest(selected.getId(), target.getId());
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    private void refreshSelectedUserPanels() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        requestsBox.getChildren().clear();
        if (selected == null) {
            friendsListView.setItems(FXCollections.observableArrayList());
            friendsPageLabel.setText("");
            return;
        }

        Page<User> friendsPage = service.getFriendsOnPage(selected.getId(),
                new Pageable(friendsPageNumber, service.getPageSize()));
        friendsListView.setItems(FXCollections.observableArrayList(
                friendsPage.getElementsOnPage().stream().map(User::toString).toList()));
        friendsPageLabel.setText("Page " + (friendsPageNumber + 1) + " of " + totalPages(friendsPage));

        for (CererePrietenie request : service.getPendingRequestsFor(selected.getId())) {
            User from = service.findUser(request.getFrom());
            Label label = new Label(from.getUsername() + " wants to be friends");
            Button accept = new Button("Accept");
            Button reject = new Button("Reject");
            accept.setOnAction(e -> respond(request, true));
            reject.setOnAction(e -> respond(request, false));
            requestsBox.getChildren().add(new HBox(8, label, accept, reject));
        }
    }

    private void respond(CererePrietenie request, boolean accept) {
        try {
            service.respondToFriendRequest(request.getId(), request.getTo(), accept);
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    @FXML
    private void onPreviousFriendsPage() {
        friendsPageNumber = Math.max(0, friendsPageNumber - 1);
        refreshSelectedUserPanels();
    }

    @FXML
    private void onNextFriendsPage() {
        friendsPageNumber++;
        refreshSelectedUserPanels();
    }
}
