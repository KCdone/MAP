package util.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for an observable: keeps the list of observers and notifies them with a
 * typed event. Thread-safe enough for this app's use (a snapshot of the observer list is
 * notified, so an observer removing itself during an update does not throw).
 *
 * @param <E> the type of event this observable publishes
 */
public abstract class AbstractObservable<E> {
    private final List<Observer<E>> observers = new ArrayList<>();

    /**
     * @param observer the observer to notify from now on
     */
    public void addObserver(Observer<E> observer) {
        observers.add(observer);
    }

    /**
     * @param observer the observer to stop notifying (called when its window closes)
     */
    public void removeObserver(Observer<E> observer) {
        observers.remove(observer);
    }

    /**
     * @param event the event every registered observer is notified with
     */
    protected void notifyObservers(E event) {
        new ArrayList<>(observers).forEach(observer -> observer.update(event));
    }
}
