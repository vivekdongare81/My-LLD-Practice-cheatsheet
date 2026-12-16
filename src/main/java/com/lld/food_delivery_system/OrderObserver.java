package com.lld.food_delivery_system;

public interface OrderObserver {
  void onOrderUpdate(Order order);
}
