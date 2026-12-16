package com.lld.online_shopping_system;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Inventory {
  private final Map<String, AtomicInteger> stock = new ConcurrentHashMap<>();

  public void addStock(String productId, int quantity) {
    stock.computeIfAbsent(productId, k -> new AtomicInteger()).addAndGet(quantity);
  }

  // compare-and-set loop: stock never goes below zero
  public boolean reserve(String productId, int quantity) {
    AtomicInteger available = stock.get(productId);
    if (available == null) {
      return false;
    }
    while (true) {
      int current = available.get();
      if (current < quantity) {
        return false;
      }
      if (available.compareAndSet(current, current - quantity)) {
        return true;
      }
    }
  }

  public void release(String productId, int quantity) {
    stock.get(productId).addAndGet(quantity);
  }

  public int getStock(String productId) {
    AtomicInteger available = stock.get(productId);
    return available == null ? 0 : available.get();
  }
}
