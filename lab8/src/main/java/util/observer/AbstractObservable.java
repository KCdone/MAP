package util.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for an observable: keeps the list of observers and notifies them all.
 */
public abstract class AbstractObservable {
    private final List<Observer> observers = new ArrayList<>();

    /**
     * @param observer the observer to notify from now on
     */
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    /**
     * Notifies every registered observer that the data has changed.
     */
    protected void notifyObservers() {
        observers.forEach(Observer::update);
    }
}
