package repository.db;

import domain.Message;
import exceptions.RepositoryException;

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
 * JDBC repository for messages, backed by the {@code messages} and {@code message_recipients}
 * tables. Not a generic Repository: messages are never updated or deleted, only sent and
 * read back, so only the operations the application actually needs are exposed.
 */
public class MessageDbRepository {
    private final String url;
    private final String user;
    private final String password;

    /**
     * @param url      the JDBC url of the database
     * @param user     the database user
     * @param password the database password
     */
    public MessageDbRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Inserts the message and its recipients; the id column is not written, the database
     * generates it and the generated value is set on the entity.
     *
     * @param message the message to save (its id is ignored and then overwritten)
     * @return the saved message, with its generated id
     * @throws RepositoryException if the database cannot be reached
     */
    public Message save(Message message) {
        String insertMessage = "INSERT INTO messages (from_id, text, date, reply_to) VALUES (?, ?, ?, ?)";
        String insertRecipient = "INSERT INTO message_recipients (message_id, to_id) VALUES (?, ?)";
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            long messageId;
            try (PreparedStatement statement = connection.prepareStatement(insertMessage,
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, message.getFromId());
                statement.setString(2, message.getText());
                statement.setTimestamp(3, Timestamp.valueOf(message.getDate()));
                if (message.getReplyTo() != null) {
                    statement.setLong(4, message.getReplyTo());
                } else {
                    statement.setNull(4, java.sql.Types.BIGINT);
                }
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    messageId = keys.getLong(1);
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(insertRecipient)) {
                for (Long toId : message.getToIds()) {
                    statement.setLong(1, messageId);
                    statement.setLong(2, toId);
                    statement.addBatch();
                }
                statement.executeBatch();
            }
            message.setId(messageId);
            return message;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot save the message: " + e.getMessage(), e);
        }
    }

    /**
     * The conversation between two users: every message sent by one of them to the other,
     * found with a single SELECT (a join on message_recipients), ordered by date. A message
     * sent to several friends at once appears here too, as long as the other user is one
     * of its recipients.
     *
     * @param userId1 the id of one of the users
     * @param userId2 the id of the other user
     * @return the conversation, in chronological order
     * @throws RepositoryException if the database cannot be reached
     */
    public List<Message> findConversation(Long userId1, Long userId2) {
        String sql = "SELECT DISTINCT m.id, m.from_id, m.text, m.date, m.reply_to "
                + "FROM messages m JOIN message_recipients r ON r.message_id = m.id "
                + "WHERE (m.from_id = ? AND r.to_id = ?) OR (m.from_id = ? AND r.to_id = ?) "
                + "ORDER BY m.date";
        List<Message> result = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId1);
            statement.setLong(2, userId2);
            statement.setLong(3, userId2);
            statement.setLong(4, userId1);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    result.add(toMessage(resultSet));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the conversation: " + e.getMessage(), e);
        }
    }

    /**
     * @param messageId the id of a message
     * @return the message, or null if there is no message with this id
     * @throws RepositoryException if the database cannot be reached
     */
    public Message findOne(Long messageId) {
        String sql = "SELECT id, from_id, text, date, reply_to FROM messages WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, messageId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? toMessage(resultSet) : null;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot read the message with id " + messageId + ": " + e.getMessage(), e);
        }
    }

    /**
     * @param messageId the id of a message
     * @param userId    the id of a user
     * @return true if the user is one of the recipients of the message
     * @throws RepositoryException if the database cannot be reached
     */
    public boolean isRecipient(Long messageId, Long userId) {
        String sql = "SELECT 1 FROM message_recipients WHERE message_id = ? AND to_id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, messageId);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Cannot check the recipients of message " + messageId + ": "
                    + e.getMessage(), e);
        }
    }

    private Message toMessage(ResultSet resultSet) throws SQLException {
        long replyTo = resultSet.getLong("reply_to");
        Long replyToOrNull = resultSet.wasNull() ? null : replyTo;
        return new Message(resultSet.getLong("id"), resultSet.getLong("from_id"), List.of(),
                resultSet.getString("text"), resultSet.getTimestamp("date").toLocalDateTime(), replyToOrNull);
    }
}
