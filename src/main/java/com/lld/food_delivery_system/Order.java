package com.lld.food_delivery_system;

import java.util.List;

public class Order {
  private final String id;
  private final Customer customer;
  private final Restaurant restaurant;
  private final List<OrderItem> items;
  private final double total;
  private OrderStatus status = OrderStatus.PENDING; // guarded by "this"
  private DeliveryAgent agent;

  public Order(String id, Customer customer, Restaurant restaurant, List<OrderItem> items) {
    this.id = id;
    this.customer = customer;
    this.restaurant = restaurant;
    this.items = List.copyOf(items);
    this.total = items.stream().mapToDouble(OrderItem::getTotal).sum();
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

  public synchronized DeliveryAgent getAgent() {
    return agent;
  }

  public synchronized void setAgent(DeliveryAgent agent) {
    this.agent = agent;
  }

  public String getId() {
    return id;
  }

  public Customer getCustomer() {
    return customer;
  }

  public Restaurant getRestaurant() {
    return restaurant;
  }

  public List<OrderItem> getItems() {
    return items;
  }

  public double getTotal() {
    return total;
  }
}
