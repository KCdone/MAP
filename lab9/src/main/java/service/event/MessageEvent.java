package service.event;

import domain.Message;

/**
 * Published after a message was sent; concerns the sender's and every recipient's window.
 *
 * @param message the message that was sent
 */
public record MessageEvent(Message message) implements NetworkEvent {
}
