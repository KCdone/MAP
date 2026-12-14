package service.event;

import domain.Friendship;

/**
 * Published after a friend request was accepted and the friendship created; concerns
 * both users' windows, which should reload only their current page of friends.
 *
 * @param friendship the friendship that was created
 */
public record FriendshipEvent(Friendship friendship) implements NetworkEvent {
}
