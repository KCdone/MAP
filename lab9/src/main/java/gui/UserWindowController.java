package gui;

import domain.CererePrietenie;
import domain.Message;
import domain.User;
import exceptions.SocialNetworkException;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import service.RaportService;
import service.event.FriendRequestEvent;
import service.event.FriendshipEvent;
import service.event.MessageEvent;
import service.event.NetworkEvent;
import util.observer.Observer;
import util.paging.Page;
import util.paging.Pageable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Controller of a logged-in user's window: his friends (paginated), the pending friend
 * requests he received, and the chat with the friend(s) selected in the friends list.
 * Registers as an observer of both NetworkService and MessageService, so it reacts live
 * to events concerning this user; removes itself when the window closes.
 */
public class UserWindowController implements Observer<NetworkEvent> {
    @FXML
    private Label requestsCountLabel;
    @FXML
    private VBox requestsBox;
    @FXML
    private TextField friendRequestUsernameField;
    @FXML
    private ListView<User> friendsListView;
    @FXML
    private Label friendsPageLabel;
    @FXML
    private Label chatTitleLabel;
    @FXML
    private ListView<String> chatListView;
    @FXML
    private Label replyingLabel;
    @FXML
    private TextField messageField;

    private AppContext context;
    private User currentUser;
    private int friendsPageNumber = 0;
    private Long currentChatPartnerId;
    private final List<Message> chatMessages = new ArrayList<>();
    private Long replyToId;

    /**
     * @param context the services shared by every window of the application
     * @param user    the logged-in user this window belongs to
     */
    public void setContext(AppContext context, User user) {
        this.context = context;
        this.currentUser = user;
        context.networkService().addObserver(this);
        context.messageService().addObserver(this);

        friendsListView.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(User item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getUsername());
            }
        });
        friendsListView.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        friendsListView.getSelectionModel().getSelectedItems()
                .addListener((ListChangeListener<User>) change -> onFriendsSelectionChanged());

        loadFriendsPage(0);
        loadPendingRequests();
    }

    /**
     * Called by LoginController's setOnCloseRequest, so this window stops being notified
     * about changes after it is closed.
     */
    public void onWindowClosing() {
        context.networkService().removeObserver(this);
        context.messageService().removeObserver(this);
    }

    /**
     * {@inheritDoc} Reacts only to the events concerning this user; may run on a
     * background thread (an async send on another window, an incoming notification),
     * so every reaction is wrapped in Platform.runLater.
     */
    @Override
    public void update(NetworkEvent event) {
        if (event instanceof MessageEvent messageEvent) {
            Message message = messageEvent.message();
            if (message.getFromId().equals(currentUser.getId())) {
                return; // this window already showed its own message via the send callback
            }
            if (message.getFromId().equals(currentChatPartnerId) && message.getToIds().contains(currentUser.getId())) {
                Platform.runLater(() -> {
                    chatMessages.add(message);
                    chatListView.getItems().add(format(message));
                });
            }
        } else if (event instanceof FriendRequestEvent requestEvent) {
            if (requestEvent.request().getTo().equals(currentUser.getId())) {
                Platform.runLater(this::loadPendingRequests);
            }
        } else if (event instanceof FriendshipEvent friendshipEvent) {
            if (friendshipEvent.friendship().involves(currentUser.getId())) {
                Platform.runLater(() -> loadFriendsPage(friendsPageNumber));
            }
        }
    }

    // ------------------------------------------------------------------ friends & requests

    private void loadFriendsPage(int pageNumber) {
        Page<User> page = context.networkService()
                .getFriendsOnPage(currentUser.getId(), new Pageable(pageNumber, context.networkService().getPageSize()));
        List<User> selectedBefore = new ArrayList<>(friendsListView.getSelectionModel().getSelectedItems());
        friendsListView.setItems(FXCollections.observableArrayList(page.getElementsOnPage()));
        for (int i = 0; i < friendsListView.getItems().size(); i++) {
            User user = friendsListView.getItems().get(i);
            if (selectedBefore.stream().anyMatch(u -> u.getId().equals(user.getId()))) {
                friendsListView.getSelectionModel().select(i);
            }
        }
        friendsPageNumber = pageNumber;
        int totalPages = (int) Math.max(1,
                (page.getTotalNumberOfElements() + context.networkService().getPageSize() - 1)
                        / context.networkService().getPageSize());
        friendsPageLabel.setText("Page " + (pageNumber + 1) + " of " + totalPages);
    }

    @FXML
    private void onPreviousFriendsPage() {
        loadFriendsPage(Math.max(0, friendsPageNumber - 1));
    }

    @FXML
    private void onNextFriendsPage() {
        loadFriendsPage(friendsPageNumber + 1);
    }

    private void onFriendsSelectionChanged() {
        List<User> selected = friendsListView.getSelectionModel().getSelectedItems();
        replyToId = null;
        replyingLabel.setText("");
        if (selected.size() == 1) {
            currentChatPartnerId = selected.get(0).getId();
            chatTitleLabel.setText("Chat with " + selected.get(0).getUsername());
            loadConversation();
        } else {
            currentChatPartnerId = null;
            chatMessages.clear();
            chatListView.setItems(FXCollections.observableArrayList());
            chatTitleLabel.setText(selected.isEmpty() ? "Select a friend to chat with"
                    : "Several friends selected: Send will message all of them");
        }
    }

    private void loadPendingRequests() {
        List<CererePrietenie> pending = context.networkService().getPendingRequestsFor(currentUser.getId());
        requestsCountLabel.setText("New requests (" + pending.size() + ")");
        requestsBox.getChildren().clear();
        for (CererePrietenie request : pending) {
            User from = context.networkService().findUser(request.getFrom());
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
            context.networkService().respondToFriendRequest(request.getId(), currentUser.getId(), accept);
            loadPendingRequests();
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    @FXML
    private void onSendFriendRequest() {
        try {
            User target = context.networkService().findUserByUsername(friendRequestUsernameField.getText());
            context.networkService().sendFriendRequest(currentUser.getId(), target.getId());
            friendRequestUsernameField.clear();
        } catch (SocialNetworkException e) {
            MessageAlert.show(e.getMessage());
        }
    }

    // ------------------------------------------------------------------ chat

    private void loadConversation() {
        List<Message> conversation = context.messageService().conversation(currentUser.getId(), currentChatPartnerId);
        chatMessages.clear();
        chatMessages.addAll(conversation);
        chatListView.setItems(FXCollections.observableArrayList(conversation.stream().map(this::format).toList()));
    }

    private String format(Message message) {
        String sender = message.getFromId().equals(currentUser.getId()) ? "You"
                : context.networkService().findUser(message.getFromId()).getUsername();
        String time = message.getDate().toLocalTime().withSecond(0).withNano(0).toString();
        String replyPrefix = replySnippet(message);
        return "[" + time + "] " + sender + ": " + replyPrefix + message.getText();
    }

    private String replySnippet(Message message) {
        if (message.getReplyTo() == null) {
            return "";
        }
        return chatMessages.stream()
                .filter(Objects::nonNull)
                .filter(m -> m.getId().equals(message.getReplyTo()))
                .findFirst()
                .map(original -> "(Re: " + truncate(original.getText()) + ") ")
                .orElse("(Re) ");
    }

    private String truncate(String text) {
        return text.length() <= 25 ? text : text.substring(0, 25) + "...";
    }

    @FXML
    private void onReply() {
        int index = chatListView.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= chatMessages.size()) {
            MessageAlert.show("Select a message in the conversation to reply to.");
            return;
        }
        Message selected = chatMessages.get(index);
        if (selected == null) {
            MessageAlert.show("That message has not been sent yet.");
            return;
        }
        replyToId = selected.getId();
        replyingLabel.setText("Replying to: " + truncate(selected.getText()));
    }

    @FXML
    private void onCancelReply() {
        replyToId = null;
        replyingLabel.setText("");
    }

    @FXML
    private void onSendMessage() {
        List<User> recipients = new ArrayList<>(friendsListView.getSelectionModel().getSelectedItems());
        if (recipients.isEmpty()) {
            MessageAlert.show("Select at least one friend to send the message to.");
            return;
        }
        List<Long> toIds = recipients.stream().map(User::getId).toList();
        String text = messageField.getText();
        Long replyId = replyToId;

        int placeholderIndex = -1;
        if (toIds.size() == 1 && toIds.get(0).equals(currentChatPartnerId)) {
            chatMessages.add(null);
            chatListView.getItems().add("You: sending...");
            placeholderIndex = chatMessages.size() - 1;
        }
        sendAsync(toIds, text, replyId, placeholderIndex);

        messageField.clear();
        replyToId = null;
        replyingLabel.setText("");
    }

    private void sendAsync(List<Long> toIds, String text, Long replyId, int placeholderIndex) {
        CompletableFuture.supplyAsync(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return context.messageService().sendMessage(currentUser.getId(), toIds, text, replyId);
        }, context.executor()).thenAccept(sent -> Platform.runLater(() -> {
            if (placeholderIndex >= 0) {
                chatMessages.set(placeholderIndex, sent);
                chatListView.getItems().set(placeholderIndex, format(sent));
            }
        })).exceptionally(ex -> {
            Platform.runLater(() -> {
                if (placeholderIndex >= 0) {
                    chatListView.getItems().set(placeholderIndex, "You: (not sent) " + text);
                }
                MessageAlert.show(rootMessage(ex));
            });
            return null;
        });
    }

    private String rootMessage(Throwable ex) {
        Throwable cause = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage();
    }

    // ------------------------------------------------------------------ reports (lab 8)

    @FXML
    private void onShowReports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/reports.fxml"));
            Parent root = loader.load();
            ReportsController controller = loader.getController();
            controller.setRaportService(context.raportService());
            controller.setCurrentUser(currentUser);
            Stage stage = new Stage();
            stage.setTitle("Reports - " + currentUser.getUsername());
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            MessageAlert.show("Cannot open the reports window: " + e.getMessage());
        }
    }
}
