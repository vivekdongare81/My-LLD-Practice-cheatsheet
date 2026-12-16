package com.lld.movie_ticket_booking_system.payment;

public class UpiPayment implements PaymentStrategy {
  private final String upiId;

  public UpiPayment(String upiId) {
    this.upiId = upiId;
  }

  @Override
  public boolean pay(String bookingId, double amount) {
    System.out.printf("  [UPI %s] paid %.2f for %s%n", upiId, amount, bookingId);
    return true;
  }
}
