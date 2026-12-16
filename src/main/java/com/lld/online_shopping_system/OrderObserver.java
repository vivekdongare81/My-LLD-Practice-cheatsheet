package com.lld.online_shopping_system;

public interface OrderObserver {
  void onOrderUpdate(Order order);
}
