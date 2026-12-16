package com.lld.online_shopping_system.discount;

import java.util.List;

import com.lld.online_shopping_system.OrderItem;

// Stacking rule: discounts run in stage order, each on the total left by the previous one.
//   stage 1 = item offers (buy X get Y), 2 = percentage off, 3 = flat / coupon.
public interface Discount {
  String getName();

  int getStage();

  double amountOff(List<OrderItem> items, double runningTotal);
}
