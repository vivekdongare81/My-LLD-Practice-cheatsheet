package com.lld.food_delivery_system.payment;

public interface PaymentStrategy {
  boolean pay(String orderId, double amount);
}
