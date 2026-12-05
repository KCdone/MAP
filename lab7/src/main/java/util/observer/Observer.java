package util.observer;

/**
 * An observer that is notified whenever the data it observes changes.
 */
public interface Observer {
    /**
     * Called after the observed data has changed; the observer should re-read it.
     */
    void update();
}
