package com.lld.online_shopping_system.discount;

import java.util.List;

import com.lld.online_shopping_system.OrderItem;

public class PercentageDiscount implements Discount {
  private final double percent;
  private final double maxOff;

  public PercentageDiscount(double percent, double maxOff) {
    this.percent = percent;
    this.maxOff = maxOff;
  }

  @Override
  public String getName() {
    return String.format("%.0f%% off (max %.0f)", percent, maxOff);
  }

  @Override
  public int getStage() {
    return 2;
  }

  @Override
  public double amountOff(List<OrderItem> items, double runningTotal) {
    return Math.min(runningTotal * percent / 100, maxOff);
  }
}
