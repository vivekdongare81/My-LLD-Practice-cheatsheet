package com.lld.food_delivery_system;

import java.util.Map;
import java.util.Set;

public enum OrderStatus {
  PENDING,
  CONFIRMED,
  PREPARING,
  OUT_FOR_DELIVERY,
  DELIVERED,
  CANCELLED;

  // transition table; cancel is allowed only before PREPARING
  private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
      PENDING, Set.of(CONFIRMED, CANCELLED),
      CONFIRMED, Set.of(PREPARING, CANCELLED),
      PREPARING, Set.of(OUT_FOR_DELIVERY),
      OUT_FOR_DELIVERY, Set.of(DELIVERED),
      DELIVERED, Set.of(),
      CANCELLED, Set.of());

  public boolean canMoveTo(OrderStatus next) {
    return NEXT.get(this).contains(next);
  }
}
