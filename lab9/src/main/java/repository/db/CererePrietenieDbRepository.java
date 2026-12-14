package repository.db;

import domain.CererePrietenie;
import domain.StatusCerere;
import exceptions.RepositoryException;
import repository.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC repository for friend requests, backed by the {@code friend_requests} table.
 * Every method opens its own connection (try-with-resources), same style as UserDbRepository.
 */
public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie> {
    private final String url;
    private final String user;
    private final String password;

    /**
     * @param url      the JDBC url of the database
     * @param user     the database user
     * @param password the database password
     */
    public CererePrietenieDbRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * {@inheritDoc}
     *
     * @throws RepositoryException if the database cannot be reached
     */
    @Override
    public CererePrietenie findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? toRequest(resultSet) : null;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the friend request with id " + id + ": " + e.getMessage(), e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws RepositoryException if the database cannot be reached
     */
    @Override
    public Iterable<CererePrietenie> findAll() {
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests ORDER BY id";
        List<CererePrietenie> result = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                result.add(toRequest(resultSet));
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the friend requests: " + e.getMessage(), e);
        }
    }

    /**
     * Inserts the request; the id column is not written, the database generates it
     * and the generated value is set on the entity. {@inheritDoc}
     *
     * @throws RepositoryException if the database cannot be reached
     */
    @Override
    public CererePrietenie save(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must not be null");
        }
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, entity.getFrom());
            statement.setLong(2, entity.getTo());
            statement.setString(3, entity.getStatus().name());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong(1));
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot save the friend request: " + e.getMessage(), e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * @throws RepositoryException if the database cannot be reached
     */
    @Override
    public CererePrietenie delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("id must not be null");
        }
        String sql = "DELETE FROM friend_requests WHERE id = ? RETURNING id, from_id, to_id, status, date";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? toRequest(resultSet) : null;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot delete the friend request with id " + id + ": " + e.getMessage(), e);
        }
    }

    /**
     * Updates only the status of the request. {@inheritDoc}
     *
     * @throws RepositoryException if the database cannot be reached
     */
    @Override
    public CererePrietenie update(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("entity must not be null");
        }
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getStatus().name());
            statement.setLong(2, entity.getId());
            int rowsUpdated = statement.executeUpdate();
            return rowsUpdated == 0 ? entity : null;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot update the friend request with id " + entity.getId() + ": "
                    + e.getMessage(), e);
        }
    }

    private CererePrietenie toRequest(ResultSet resultSet) throws SQLException {
        CererePrietenie request = new CererePrietenie(
                resultSet.getLong("from_id"),
                resultSet.getLong("to_id"),
                StatusCerere.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("date").toLocalDateTime());
        request.setId(resultSet.getLong("id"));
        return request;
    }
}
