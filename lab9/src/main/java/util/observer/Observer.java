package util.observer;

/**
 * An observer that is notified with a typed event whenever the data it observes changes.
 *
 * @param <E> the type of event this observer handles
 */
public interface Observer<E> {
    /**
     * Called after the observed data has changed. The event can be published from a
     * background thread (an async send, an incoming notification), so implementations
     * that touch the JavaFX scene graph must wrap their reaction in Platform.runLater.
     *
     * @param event the event describing what changed
     */
    void update(E event);
}
