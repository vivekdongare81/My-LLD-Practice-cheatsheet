package com.lld.online_shopping_system;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Cart {
  private final Map<String, OrderItem> items = new LinkedHashMap<>(); // guarded by "this"

  public synchronized void add(Product product, int quantity) {
    OrderItem existing = items.get(product.getId());
    int total = existing == null ? quantity : existing.getQuantity() + quantity;
    items.put(product.getId(), new OrderItem(product, total));
  }

  public synchronized List<OrderItem> getItems() {
    return List.copyOf(items.values());
  }

  public synchronized void clear() {
    items.clear();
  }
}
