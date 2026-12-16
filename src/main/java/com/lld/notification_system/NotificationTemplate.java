package com.lld.notification_system;

import java.util.Map;

// "Hi {name}, order {orderId} has shipped" + values -> final text
public class NotificationTemplate {
  private final String body;

  public NotificationTemplate(String body) {
    this.body = body;
  }

  public String render(Map<String, String> values) {
    String text = body;
    for (Map.Entry<String, String> e : values.entrySet()) {
      text = text.replace("{" + e.getKey() + "}", e.getValue());
    }
    return text;
  }
}
