package com.lld.movie_ticket_booking_system;

import java.time.Instant;

// one seat of one show; the seat itself is the lock
public class Seat {
  private final String id;
  private final SeatType type;
  private SeatStatus status = SeatStatus.AVAILABLE;
  private String bookingId;
  private Instant holdExpiresAt;

  public Seat(String id, SeatType type) {
    this.id = id;
    this.type = type;
  }

  // an expired hold counts as free, so no sweeper is needed for correctness
  public synchronized boolean isAvailable() {
    return status == SeatStatus.AVAILABLE
        || (status == SeatStatus.HELD && Instant.now().isAfter(holdExpiresAt));
  }

  public synchronized boolean tryHold(String bookingId, Instant expiresAt) {
    if (!isAvailable()) {
      return false;
    }
    status = SeatStatus.HELD;
    this.bookingId = bookingId;
    holdExpiresAt = expiresAt;
    return true;
  }

  // only the booking that still holds the seat, before expiry, can book it
  public synchronized boolean book(String bookingId) {
    if (status != SeatStatus.HELD || !bookingId.equals(this.bookingId) || Instant.now().isAfter(holdExpiresAt)) {
      return false;
    }
    status = SeatStatus.BOOKED;
    return true;
  }

  public synchronized void release(String bookingId) {
    if (bookingId.equals(this.bookingId)) {
      status = SeatStatus.AVAILABLE;
      this.bookingId = null;
    }
  }

  public String getId() {
    return id;
  }

  public SeatType getType() {
    return type;
  }
}
