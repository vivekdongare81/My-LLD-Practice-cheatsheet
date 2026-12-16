package com.lld.notification_system.event;

import java.util.Map;

import com.lld.notification_system.Priority;

public class Event {
  private final EventType type;
  private final String userId;
  private final Map<String, String> data; // template placeholder values
  private final Priority priority;

  public Event(EventType type, String userId, Map<String, String> data, Priority priority) {
    this.type = type;
    this.userId = userId;
    this.data = Map.copyOf(data);
    this.priority = priority;
  }

  public EventType getType() {
    return type;
  }

  public String getUserId() {
    return userId;
  }

  public Map<String, String> getData() {
    return data;
  }

  public Priority getPriority() {
    return priority;
  }
}
