package gui;

import domain.CererePrietenie;
import domain.Friendship;
import domain.Tuple;
import domain.User;
import domain.validators.FriendshipValidator;
import domain.validators.UserValidator;
import domain.validators.Validator;
import exceptions.RepositoryException;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryFactory;
import repository.db.MessageDbRepository;
import service.AuthService;
import service.MessageService;
import service.NetworkService;
import service.RaportService;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entry point of the JavaFX application: builds the layers (repository -&gt; service -&gt; gui)
 * through RepositoryFactory and shows the login window. Depends only on the Repository
 * interface; the concrete repositories are created by RepositoryFactory. A single
 * ExecutorService, created here and shut down in stop(), backs every asynchronous send.
 */
public class StartApplication extends Application {
    private AppContext context;

    @Override
    public void init() {
        RepositoryFactory factory = new RepositoryFactory();
        Validator<User> userValidator = new UserValidator();
        Repository<Long, User> userRepo = factory.createUserRepository(userValidator);
        Repository<Tuple<Long, Long>, Friendship> friendshipRepo =
                factory.createFriendshipRepository(new FriendshipValidator(userRepo));
        Repository<Long, CererePrietenie> friendRequestRepo = factory.createFriendRequestRepository();
        MessageDbRepository messageRepo = factory.createMessageRepository();

        NetworkService networkService = new NetworkService(userRepo, friendshipRepo, friendRequestRepo,
                factory.getPageSize());
        MessageService messageService = new MessageService(userRepo, friendshipRepo, messageRepo);
        AuthService authService = new AuthService(userRepo);
        RaportService raportService = new RaportService(userRepo, friendshipRepo, friendRequestRepo);
        ExecutorService executor = Executors.newCachedThreadPool();

        context = new AppContext(authService, networkService, messageService, raportService, executor);
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/login.fxml"));
        Parent root = loader.load();
        LoginController controller = loader.getController();
        controller.setContext(context);
        stage.setTitle("Log in - Social Network");
        stage.setScene(new Scene(root));
        stage.show();
    }

    @Override
    public void stop() {
        context.executor().shutdown();
    }

    /**
     * @param args command line arguments (not used)
     */
    public static void main(String[] args) {
        try {
            launch(args);
        } catch (RepositoryException e) {
            System.out.println("The application cannot start: " + e.getMessage());
        }
    }
}
