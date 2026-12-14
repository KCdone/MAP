package service;

import domain.CererePrietenie;
import domain.Friendship;
import domain.StatusCerere;
import domain.Tuple;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The logic of sending and answering friend requests. Depends only on the Repository
 * interface, so it can be tested with mock repositories instead of a real database.
 */
public class CererePrietenieService {
    private final Repository<Long, User> userRepo;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepo;
    private final Repository<Long, CererePrietenie> friendRequestRepo;

    /**
     * @param userRepo          the user repository
     * @param friendshipRepo    the friendship repository
     * @param friendRequestRepo the friend request repository
     */
    public CererePrietenieService(Repository<Long, User> userRepo,
                                   Repository<Tuple<Long, Long>, Friendship> friendshipRepo,
                                   Repository<Long, CererePrietenie> friendRequestRepo) {
        this.userRepo = userRepo;
        this.friendshipRepo = friendshipRepo;
        this.friendRequestRepo = friendRequestRepo;
    }

    /**
     * Sends a friend request from one user to another (status PENDING).
     *
     * @param fromId the id of the user sending the request
     * @param toId   the id of the user who should answer it
     * @return the created request
     * @throws ValidationException     if fromId equals toId, the users are already friends,
     *                                 or there is already a PENDING request between the two
     *                                 (in either direction)
     * @throws EntityNotFoundException if one of the users does not exist
     */
    public CererePrietenie sendFriendRequest(Long fromId, Long toId) {
        User from = findUser(fromId);
        User to = findUser(toId);
        if (from.getId().equals(to.getId())) {
            throw new ValidationException("A user cannot send a friend request to himself.");
        }
        if (friendshipRepo.findOne(Friendship.idFor(from.getId(), to.getId())) != null) {
            throw new ValidationException(from.getUsername() + " and " + to.getUsername() + " are already friends.");
        }
        boolean alreadyPending = Repository.stream(friendRequestRepo.findAll())
                .anyMatch(r -> r.getStatus() == StatusCerere.PENDING
                        && ((r.getFrom().equals(from.getId()) && r.getTo().equals(to.getId()))
                        || (r.getFrom().equals(to.getId()) && r.getTo().equals(from.getId()))));
        if (alreadyPending) {
            throw new ValidationException("There is already a pending friend request between "
                    + from.getUsername() + " and " + to.getUsername() + ".");
        }
        CererePrietenie request = new CererePrietenie(from.getId(), to.getId(), StatusCerere.PENDING,
                LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        friendRequestRepo.save(request);
        return request;
    }

    /**
     * Answers a friend request; only the recipient can answer it, and only once.
     * When accepted, the friendship is created.
     *
     * @param requestId   the id of the request
     * @param responderId the id of the user answering (must be the recipient of the request)
     * @param accept      true to approve the request, false to reject it
     * @return the answered request
     * @throws EntityNotFoundException if the request does not exist
     * @throws ValidationException     if responderId is not the recipient, or the request was
     *                                 already answered
     */
    public CererePrietenie respondToFriendRequest(Long requestId, Long responderId, boolean accept) {
        CererePrietenie request = Optional.ofNullable(friendRequestRepo.findOne(requestId))
                .orElseThrow(() -> new EntityNotFoundException("There is no friend request with id " + requestId + "."));
        if (!request.getTo().equals(responderId)) {
            throw new ValidationException("Only the recipient of the request can answer it.");
        }
        if (request.getStatus() != StatusCerere.PENDING) {
            throw new ValidationException("This friend request was already answered.");
        }
        request.setStatus(accept ? StatusCerere.APPROVED : StatusCerere.REJECTED);
        friendRequestRepo.update(request);
        if (accept) {
            User from = findUser(request.getFrom());
            User to = findUser(request.getTo());
            Friendship friendship = new Friendship(from.getId(), to.getId(),
                    LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
            friendshipRepo.save(friendship);
        }
        return request;
    }

    /**
     * @param userId the id of the user
     * @return the PENDING friend requests received by the user
     */
    public List<CererePrietenie> getPendingRequestsFor(Long userId) {
        return Repository.stream(friendRequestRepo.findAll())
                .filter(r -> r.getTo().equals(userId) && r.getStatus() == StatusCerere.PENDING)
                .collect(Collectors.toList());
    }

    private User findUser(Long userId) {
        if (userId == null) {
            throw new ValidationException("The user id must be specified.");
        }
        return Optional.ofNullable(userRepo.findOne(userId))
                .orElseThrow(() -> new EntityNotFoundException("There is no user with id " + userId + "."));
    }
}
