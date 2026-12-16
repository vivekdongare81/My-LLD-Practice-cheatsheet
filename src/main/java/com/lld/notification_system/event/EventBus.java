package com.lld.notification_system.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

// Publishers and subscribers only know the bus, not each other
public class EventBus {
  private final Map<EventType, List<EventListener>> listeners = new ConcurrentHashMap<>();

  public void subscribe(EventType type, EventListener listener) {
    listeners.computeIfAbsent(type, t -> new CopyOnWriteArrayList<>()).add(listener);
  }

  public void publish(Event event) {
    listeners.getOrDefault(event.getType(), List.of()).forEach(l -> l.onEvent(event));
  }
}
