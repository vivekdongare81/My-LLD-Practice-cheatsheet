package com.lld.online_shopping_system.discount;

import java.util.List;

import com.lld.online_shopping_system.OrderItem;

// for every X+Y units of one product, Y are free
public class BuyXGetYDiscount implements Discount {
  private final String productId;
  private final int buy;
  private final int free;

  public BuyXGetYDiscount(String productId, int buy, int free) {
    this.productId = productId;
    this.buy = buy;
    this.free = free;
  }

  @Override
  public String getName() {
    return "Buy " + buy + " get " + free + " (" + productId + ")";
  }

  @Override
  public int getStage() {
    return 1;
  }

  @Override
  public double amountOff(List<OrderItem> items, double runningTotal) {
    return items.stream()
        .filter(i -> i.getProduct().getId().equals(productId))
        .mapToDouble(i -> (i.getQuantity() / (buy + free)) * free * i.getProduct().getPrice())
        .sum();
  }
}
