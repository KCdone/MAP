package service;

import domain.User;
import exceptions.ValidationException;
import repository.Repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Checks a username/password login attempt. The check happens here, not in the GUI
 * controller: LoginController only calls login() and shows whatever message it throws.
 * Passwords are never kept or compared in clear text, only as their SHA-256 hash.
 */
public class AuthService {
    private final Repository<Long, User> userRepo;

    /**
     * @param userRepo the user repository
     */
    public AuthService(Repository<Long, User> userRepo) {
        this.userRepo = userRepo;
    }

    /**
     * @param username the username
     * @param password the password, in clear text
     * @return the authenticated user
     * @throws ValidationException if the username or the password is wrong (the same
     *                             message either way, so a wrong guess cannot tell which
     *                             one was incorrect)
     */
    public User login(String username, String password) {
        Optional<User> user = Repository.stream(userRepo.findAll())
                .filter(u -> u.getUsername().equalsIgnoreCase(username == null ? "" : username.trim()))
                .findFirst();
        if (user.isEmpty() || !hash(password).equals(user.get().getPassword())) {
            throw new ValidationException("Wrong username or password.");
        }
        return user.get();
    }

    private String hash(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((password == null ? "" : password).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available.", e);
        }
    }
}
