package com.lld.notification_system;

import java.util.Map;

import com.lld.notification_system.event.Event;
import com.lld.notification_system.event.EventBus;
import com.lld.notification_system.event.EventType;

// a business service - publishes events, knows nothing about notifications
public class OrderService {
  private final EventBus eventBus;

  public OrderService(EventBus eventBus) {
    this.eventBus = eventBus;
  }

  public void shipOrder(String orderId, String userId) {
    eventBus.publish(new Event(EventType.ORDER_SHIPPED, userId, Map.of("orderId", orderId), Priority.NORMAL));
  }

  public void paymentFailed(String orderId, String userId) {
    eventBus.publish(new Event(EventType.PAYMENT_FAILED, userId, Map.of("orderId", orderId), Priority.HIGH));
  }
}
