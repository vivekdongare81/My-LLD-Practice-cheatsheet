package com.lld.online_shopping_system;

public class User {
  private final String id;
  private final String name;
  private final Cart cart = new Cart();

  public User(String id, String name) {
    this.id = id;
    this.name = name;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public Cart getCart() {
    return cart;
  }
}
