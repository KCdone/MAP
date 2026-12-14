package service;

import domain.User;

/**
 * A user together with the number of friends he has (R2).
 *
 * @param user        the user
 * @param friendCount the number of friends of the user
 */
public record UserFriendCount(User user, long friendCount) {
}
