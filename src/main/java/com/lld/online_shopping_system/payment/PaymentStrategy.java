package com.lld.online_shopping_system.payment;

public interface PaymentStrategy {
  boolean pay(String orderId, double amount);
}
