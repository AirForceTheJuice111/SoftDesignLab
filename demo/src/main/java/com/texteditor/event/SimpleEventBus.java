package com.texteditor.event;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class SimpleEventBus implements EventBus {
    private final Map<EventType, List<Observer>> observers = new EnumMap<>(EventType.class);

    @Override
    public synchronized void publish(Event event) {
        List<Observer> eventObservers = observers.get(event.getType());
        if (eventObservers == null) {
            return;
        }
        for (Observer observer : new ArrayList<>(eventObservers)) {
            observer.update(event);
        }
    }

    @Override
    public synchronized void subscribe(EventType type, Observer observer) {
        observers.computeIfAbsent(type, key -> new ArrayList<>()).add(observer);
    }

    @Override
    public synchronized void unsubscribe(EventType type, Observer observer) {
        List<Observer> list = observers.get(type);
        if (list != null) {
            list.remove(observer);
            if (list.isEmpty()) {
                observers.remove(type);
            }
        }
    }
}

