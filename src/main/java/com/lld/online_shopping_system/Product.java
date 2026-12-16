package com.lld.online_shopping_system;

public class Product {
  private final String id;
  private final String name;
  private final Category category;
  private final double price;

  public Product(String id, String name, Category category, double price) {
    this.id = id;
    this.name = name;
    this.category = category;
    this.price = price;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Category getCategory() {
    return category;
  }

  public double getPrice() {
    return price;
  }
}
