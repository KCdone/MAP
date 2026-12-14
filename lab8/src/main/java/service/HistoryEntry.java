package service;

import java.time.LocalDateTime;

/**
 * A single event in a user's history (R1): a friendship created, or a friend request
 * sent/received with its status.
 *
 * @param date        the moment the event happened
 * @param description the event as text, ready to display
 */
public record HistoryEntry(LocalDateTime date, String description) {
}
