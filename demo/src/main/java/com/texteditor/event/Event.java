package com.texteditor.event;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class Event {
    private final EventType type;
    private final Instant timestamp;
    private final Map<String, Object> payload;

    public Event(EventType type, Map<String, Object> payload) {
        this.type = type;
        this.timestamp = Instant.now();
        this.payload = payload == null ? Collections.emptyMap() : Collections.unmodifiableMap(new HashMap<>(payload));
    }

    public EventType getType() {
        return type;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> clazz) {
        Object value = payload.get(key);
        if (value == null) {
            return null;
        }
        if (!clazz.isInstance(value)) {
            throw new IllegalStateException("Payload value for key " + key + " is not of type " + clazz.getSimpleName());
            }
        return (T) value;
    }
}

