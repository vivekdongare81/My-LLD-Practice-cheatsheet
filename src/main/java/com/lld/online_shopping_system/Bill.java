package com.lld.online_shopping_system;

import java.util.ArrayList;
import java.util.List;

// price breakdown, printed line by line
public class Bill {
  private final List<String> lines = new ArrayList<>();
  private double total;

  public Bill(List<OrderItem> items) {
    for (OrderItem item : items) {
      lines.add(String.format("  %-28s x%d %10.2f", item.getProduct().getName(), item.getQuantity(), item.getTotal()));
      total += item.getTotal();
    }
    lines.add(String.format("  %-31s %10.2f", "Subtotal", total));
  }

  // total never goes below zero
  public void applyDiscount(String name, double amountOff) {
    double off = Math.min(amountOff, total);
    total -= off;
    lines.add(String.format("  %-31s %10.2f", name, -off));
  }

  public double getTotal() {
    return total;
  }

  @Override
  public String toString() {
    return String.join("\n", lines) + String.format("%n  %-31s %10.2f", "TOTAL", total);
  }
}
