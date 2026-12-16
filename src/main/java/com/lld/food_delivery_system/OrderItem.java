package com.lld.food_delivery_system;

public class OrderItem {
  private final Item item;
  private final int quantity;

  public OrderItem(Item item, int quantity) {
    if (quantity <= 0) {
      throw new IllegalArgumentException("Quantity must be positive");
    }
    this.item = item;
    this.quantity = quantity;
  }

  public double getTotal() {
    return item.getPrice() * quantity;
  }
}
