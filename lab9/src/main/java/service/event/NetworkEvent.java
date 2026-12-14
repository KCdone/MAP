package service.event;

/**
 * Marker for the events published by NetworkService and MessageService. A window observes
 * both services and reacts only to the events that concern the user it belongs to.
 */
public interface NetworkEvent {
}
