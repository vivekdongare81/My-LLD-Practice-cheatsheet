package com.lld.online_shopping_system.payment;

public class UpiPayment implements PaymentStrategy {
  private final String upiId;

  public UpiPayment(String upiId) {
    this.upiId = upiId;
  }

  @Override
  public boolean pay(String orderId, double amount) {
    System.out.printf("  [UPI %s] paid %.2f for %s%n", upiId, amount, orderId);
    return true;
  }
}
