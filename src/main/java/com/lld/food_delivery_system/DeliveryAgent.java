package com.lld.food_delivery_system;

import java.util.concurrent.atomic.AtomicReference;

public class DeliveryAgent {
  private final String id;
  private final String name;
  private final Location location;
  private final AtomicReference<String> currentOrderId = new AtomicReference<>(); // null = free

  public DeliveryAgent(String id, String name, Location location) {
    this.id = id;
    this.name = name;
    this.location = location;
  }

  // compare-and-set: an agent can hold only one order
  public boolean tryAssign(String orderId) {
    return currentOrderId.compareAndSet(null, orderId);
  }

  public void release(String orderId) {
    currentOrderId.compareAndSet(orderId, null);
  }

  public boolean isAvailable() {
    return currentOrderId.get() == null;
  }

  public String getCurrentOrderId() {
    return currentOrderId.get();
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Location getLocation() {
    return location;
  }
}
