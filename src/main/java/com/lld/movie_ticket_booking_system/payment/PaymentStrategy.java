package com.lld.movie_ticket_booking_system.payment;

public interface PaymentStrategy {
  boolean pay(String bookingId, double amount);
}
