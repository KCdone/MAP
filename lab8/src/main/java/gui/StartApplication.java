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
import service.NetworkService;
import service.RaportService;

import java.io.IOException;

/**
 * Entry point of the JavaFX application: builds the layers (repository -&gt; service -&gt; gui)
 * through RepositoryFactory and shows the main window. Depends only on the Repository
 * interface; the concrete repositories are created by RepositoryFactory.
 */
public class StartApplication extends Application {
    private NetworkService service;
    private RaportService raportService;

    @Override
    public void init() {
        RepositoryFactory factory = new RepositoryFactory();
        Validator<User> userValidator = new UserValidator();
        Repository<Long, User> userRepo = factory.createUserRepository(userValidator);
        Repository<Tuple<Long, Long>, Friendship> friendshipRepo =
                factory.createFriendshipRepository(new FriendshipValidator(userRepo));
        Repository<Long, CererePrietenie> friendRequestRepo = factory.createFriendRequestRepository();
        service = new NetworkService(userRepo, friendshipRepo, friendRequestRepo, factory.getPageSize());
        raportService = new RaportService(userRepo, friendshipRepo, friendRequestRepo);
    }

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Parent root = loader.load();
        MainController controller = loader.getController();
        controller.setService(service);
        controller.setRaportService(raportService);
        stage.setTitle("Social Network");
        stage.setScene(new Scene(root));
        stage.show();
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
