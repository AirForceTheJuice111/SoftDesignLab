package com.texteditor.event;

public interface EventBus {
    void publish(Event event);
    void subscribe(EventType type, Observer observer);
    void unsubscribe(EventType type, Observer observer);
}

