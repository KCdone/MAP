package service;

import domain.User;

/**
 * A friendship suggestion (R3): a user who is not yet a friend of the current user,
 * together with how many friends they have in common.
 *
 * @param user          the suggested user
 * @param mutualFriends the number of friends in common with the current user
 */
public record FriendSuggestion(User user, long mutualFriends) {
}
