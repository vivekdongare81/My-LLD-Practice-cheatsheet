package com.lld.food_delivery_system;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Restaurant {
  private final String id;
  private final String name;
  private final Location location;
  private final Map<String, Item> menu = new ConcurrentHashMap<>();

  public Restaurant(String id, String name, Location location) {
    this.id = id;
    this.name = name;
    this.location = location;
  }

  public void addItem(Item item) {
    menu.put(item.getId(), item);
  }

  public Item getItem(String itemId) {
    Item item = menu.get(itemId);
    if (item == null || !item.isAvailable()) {
      throw new IllegalArgumentException("Item " + itemId + " is not available at " + name);
    }
    return item;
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
