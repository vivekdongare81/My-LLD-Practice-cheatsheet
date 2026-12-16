package com.lld.online_shopping_system;

public enum OrderStatus {
  PENDING,
  PLACED,
  SHIPPED,
  DELIVERED,
  CANCELLED;

  public boolean canMoveTo(OrderStatus next) {
    return switch (this) {
      case PENDING -> next == PLACED || next == CANCELLED;
      case PLACED -> next == SHIPPED || next == CANCELLED;
      case SHIPPED -> next == DELIVERED;
      case DELIVERED, CANCELLED -> false;
    };
  }
}
