package com.lld.movie_ticket_booking_system;

public enum BookingStatus {
  PENDING,   // seats held, waiting for payment
  CONFIRMED,
  CANCELLED,
  EXPIRED    // hold timed out before payment
}
