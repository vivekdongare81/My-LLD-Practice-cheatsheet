package com.lld.online_shopping_system;

import java.util.List;

public class Order {
  private final String id;
  private final User user;
  private final List<OrderItem> items;
  private final double totalPrice;
  private OrderStatus status = OrderStatus.PENDING; // guarded by "this"

  public Order(String id, User user, List<OrderItem> items, double totalPrice) {
    this.id = id;
    this.user = user;
    this.items = List.copyOf(items);
    this.totalPrice = totalPrice;
  }

  public synchronized void moveTo(OrderStatus next) {
    if (!status.canMoveTo(next)) {
      throw new IllegalStateException("Order " + id + " can not go " + status + " -> " + next);
    }
    status = next;
  }

  public synchronized OrderStatus getStatus() {
    return status;
  }

  public String getId() {
    return id;
  }

  public User getUser() {
    return user;
  }

  public List<OrderItem> getItems() {
    return items;
  }

  public double getTotalPrice() {
    return totalPrice;
  }
}
