package service.event;

import domain.CererePrietenie;

/**
 * Published after a friend request was sent; concerns the recipient's window
 * (shown as a new entry in its pending-requests indicator).
 *
 * @param request the friend request that was sent
 */
public record FriendRequestEvent(CererePrietenie request) implements NetworkEvent {
}
