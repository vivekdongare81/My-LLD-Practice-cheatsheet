package com.lld.food_delivery_system;

public class Item {
  private final String id;
  private final String name;
  private final double price;
  private volatile boolean available = true;

  public Item(String id, String name, double price) {
    this.id = id;
    this.name = name;
    this.price = price;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public double getPrice() {
    return price;
  }

  public boolean isAvailable() {
    return available;
  }

  public void setAvailable(boolean available) {
    this.available = available;
  }
}
