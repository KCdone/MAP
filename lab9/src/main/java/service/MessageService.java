package service;

import domain.Friendship;
import domain.Message;
import domain.Tuple;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;
import repository.db.MessageDbRepository;
import service.event.MessageEvent;
import service.event.NetworkEvent;
import util.observer.AbstractObservable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * The logic of sending messages and reading a conversation. Depends on the user and
 * friendship repositories only to check the rules; messages themselves are kept in
 * MessageDbRepository, since friend requests require repository.type=DATABASE anyway.
 * Observable: publishes a MessageEvent after every message sent, so every open window
 * (sender and recipients) can react without rereading the whole conversation.
 */
public class MessageService extends AbstractObservable<NetworkEvent> {
    private final Repository<Long, User> userRepo;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepo;
    private final MessageDbRepository messageRepo;

    /**
     * @param userRepo       the user repository
     * @param friendshipRepo the friendship repository
     * @param messageRepo    the message repository
     */
    public MessageService(Repository<Long, User> userRepo, Repository<Tuple<Long, Long>, Friendship> friendshipRepo,
                           MessageDbRepository messageRepo) {
        this.userRepo = userRepo;
        this.friendshipRepo = friendshipRepo;
        this.messageRepo = messageRepo;
    }

    /**
     * Sends a message from one user to one or more of his friends.
     *
     * @param fromId  the id of the sender
     * @param toIds   the ids of the recipients (every one of them must be a friend of fromId)
     * @param text    the text of the message, must not be blank
     * @param replyTo the id of the message this one replies to, or null for a new message;
     *                if given, fromId must be one of its recipients
     * @return the sent message, with its generated id
     * @throws ValidationException     if toIds is empty, text is blank, a recipient is not a
     *                                 friend of the sender, or replyTo was not received by fromId
     * @throws EntityNotFoundException if the sender, a recipient, or the replied-to message
     *                                 does not exist
     */
    public Message sendMessage(Long fromId, List<Long> toIds, String text, Long replyTo) {
        findUser(fromId);
        if (toIds == null || toIds.isEmpty()) {
            throw new ValidationException("Choose at least one recipient.");
        }
        if (text == null || text.isBlank()) {
            throw new ValidationException("The message must not be empty.");
        }
        for (Long toId : toIds) {
            findUser(toId);
            if (friendshipRepo.findOne(Friendship.idFor(fromId, toId)) == null) {
                throw new ValidationException(findUser(toId).getUsername() + " is not a friend of "
                        + findUser(fromId).getUsername() + ".");
            }
        }
        if (replyTo != null) {
            if (messageRepo.findOne(replyTo) == null) {
                throw new EntityNotFoundException("There is no message with id " + replyTo + ".");
            }
            if (!messageRepo.isRecipient(replyTo, fromId)) {
                throw new ValidationException("You can only reply to a message you received.");
            }
        }

        Message message = new Message(null, fromId, toIds, text.trim(), LocalDateTime.now(), replyTo);
        messageRepo.save(message);
        notifyObservers(new MessageEvent(message));
        return message;
    }

    /**
     * @param userId1 the id of one of the users
     * @param userId2 the id of the other user
     * @return the conversation between the two users, in chronological order
     */
    public List<Message> conversation(Long userId1, Long userId2) {
        return messageRepo.findConversation(userId1, userId2);
    }

    /**
     * @param messageId the id of a message, or null
     * @return the message, if messageId is not null and it exists
     */
    public Optional<Message> findMessage(Long messageId) {
        return messageId == null ? Optional.empty() : Optional.ofNullable(messageRepo.findOne(messageId));
    }

    private User findUser(Long userId) {
        if (userId == null) {
            throw new ValidationException("The user id must be specified.");
        }
        return Optional.ofNullable(userRepo.findOne(userId))
                .orElseThrow(() -> new EntityNotFoundException("There is no user with id " + userId + "."));
    }
}
