package service;

import domain.CererePrietenie;
import domain.Friendship;
import domain.Tuple;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds the reports shown in the GUI (R1-R4). Depends only on the Repository interface,
 * like NetworkService; does not modify any data. The results are records, never Maps,
 * so the GUI does not need to know how a report was computed.
 */
public class RaportService {
    private final Repository<Long, User> userRepo;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepo;
    private final Repository<Long, CererePrietenie> friendRequestRepo;

    /**
     * @param userRepo          the user repository
     * @param friendshipRepo    the friendship repository
     * @param friendRequestRepo the friend request repository
     */
    public RaportService(Repository<Long, User> userRepo,
                          Repository<Tuple<Long, Long>, Friendship> friendshipRepo,
                          Repository<Long, CererePrietenie> friendRequestRepo) {
        this.userRepo = userRepo;
        this.friendshipRepo = friendshipRepo;
        this.friendRequestRepo = friendRequestRepo;
    }

    /**
     * R1: the friendships created and the friend requests sent/received by a user between
     * two dates (inclusive), sorted chronologically.
     *
     * @param userId the id of the user
     * @param from   the start of the period
     * @param to     the end of the period
     * @return the history entries in the period, sorted by date
     * @throws ValidationException     if from is after to
     * @throws EntityNotFoundException if the user does not exist
     */
    public List<HistoryEntry> history(Long userId, LocalDateTime from, LocalDateTime to) {
        findUser(userId);
        if (from.isAfter(to)) {
            throw new ValidationException("The start of the period must not be after its end.");
        }

        Stream<HistoryEntry> friendshipEntries = Repository.stream(friendshipRepo.findAll())
                .filter(f -> f.involves(userId))
                .filter(f -> !f.getDate().isBefore(from) && !f.getDate().isAfter(to))
                .map(f -> new HistoryEntry(f.getDate(), "Became friends with "
                        + findUser(f.getIdUser1().equals(userId) ? f.getIdUser2() : f.getIdUser1()).getUsername()));

        Stream<HistoryEntry> requestEntries = Repository.stream(friendRequestRepo.findAll())
                .filter(r -> r.getFrom().equals(userId) || r.getTo().equals(userId))
                .filter(r -> !r.getDate().isBefore(from) && !r.getDate().isAfter(to))
                .map(r -> new HistoryEntry(r.getDate(), describeRequest(r, userId)));

        return Stream.concat(friendshipEntries, requestEntries)
                .sorted(Comparator.comparing(HistoryEntry::date))
                .collect(Collectors.toList());
    }

    /**
     * R2: the top N users by number of friends; users with the same number of friends
     * are ordered by username.
     *
     * @param n how many users to return
     * @return the top N users with their friend count
     */
    public List<UserFriendCount> topUsersByFriendCount(int n) {
        Map<Long, Set<Long>> friendsByUser = friendsByUser();
        Map<Long, User> usersById = usersById();

        return usersById.values().stream()
                .map(u -> new UserFriendCount(u, friendsByUser.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserFriendCount::friendCount).reversed()
                        .thenComparing(stat -> stat.user().getUsername(), String.CASE_INSENSITIVE_ORDER))
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3: the friends of the friends of a user who are not already his friends, ordered
     * descending by the number of friends they have in common with him.
     *
     * @param userId the id of the user
     * @return the suggestions, ordered by the number of mutual friends
     * @throws EntityNotFoundException if the user does not exist
     */
    public List<FriendSuggestion> friendSuggestions(Long userId) {
        findUser(userId);
        Map<Long, Set<Long>> friendsByUser = friendsByUser();
        Set<Long> myFriends = friendsByUser.getOrDefault(userId, Set.of());
        Map<Long, User> usersById = usersById();

        Map<Long, Long> mutualCounts = myFriends.stream()
                .flatMap(friendId -> friendsByUser.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId) && !myFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return mutualCounts.entrySet().stream()
                .map(e -> new FriendSuggestion(usersById.get(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::mutualFriends).reversed())
                .collect(Collectors.toList());
    }

    /**
     * R4: the number of friend requests for each status.
     *
     * @return the counts, one entry per status that has at least one request
     */
    public List<StatusCount> requestCountsByStatus() {
        return Repository.stream(friendRequestRepo.findAll())
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new StatusCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(StatusCount::status))
                .collect(Collectors.toList());
    }

    /**
     * R4: the number of friendships created in each month.
     *
     * @return the counts, one entry per month that has at least one friendship, sorted chronologically
     */
    public List<MonthlyFriendships> friendshipsByMonth() {
        return Repository.stream(friendshipRepo.findAll())
                .collect(Collectors.groupingBy(f -> YearMonth.from(f.getDate()), Collectors.counting()))
                .entrySet().stream()
                .map(e -> new MonthlyFriendships(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MonthlyFriendships::month))
                .collect(Collectors.toList());
    }

    private String describeRequest(CererePrietenie request, Long userId) {
        boolean sentByUser = request.getFrom().equals(userId);
        String other = findUser(sentByUser ? request.getTo() : request.getFrom()).getUsername();
        return (sentByUser ? "Sent a friend request to " : "Received a friend request from ")
                + other + " (" + request.getStatus() + ")";
    }

    /**
     * Loads all the friendships once and groups them by user (user id -&gt; ids of his friends),
     * as suggested in the assignment, instead of a separate query per user.
     */
    private Map<Long, Set<Long>> friendsByUser() {
        return Repository.stream(friendshipRepo.findAll())
                .flatMap(f -> Stream.of(Map.entry(f.getIdUser1(), f.getIdUser2()), Map.entry(f.getIdUser2(), f.getIdUser1())))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toCollection(HashSet::new))));
    }

    private Map<Long, User> usersById() {
        return Repository.stream(userRepo.findAll()).collect(Collectors.toMap(User::getId, u -> u));
    }

    private User findUser(Long userId) {
        if (userId == null) {
            throw new ValidationException("The user id must be specified.");
        }
        return Optional.ofNullable(userRepo.findOne(userId))
                .orElseThrow(() -> new EntityNotFoundException("There is no user with id " + userId + "."));
    }
}
