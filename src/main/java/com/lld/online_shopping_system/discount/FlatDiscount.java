package com.lld.online_shopping_system.discount;

import java.util.List;

import com.lld.online_shopping_system.OrderItem;

// flat amount off; with minAmount > 0 it works as a coupon like "200 off above 2000"
public class FlatDiscount implements Discount {
  private final String name;
  private final double amount;
  private final double minAmount;

  public FlatDiscount(String name, double amount, double minAmount) {
    this.name = name;
    this.amount = amount;
    this.minAmount = minAmount;
  }

  @Override
  public String getName() {
    return name;
  }

  @Override
  public int getStage() {
    return 3;
  }

  @Override
  public double amountOff(List<OrderItem> items, double runningTotal) {
    return runningTotal >= minAmount ? amount : 0; // minimum is checked on the total at this stage
  }
}
