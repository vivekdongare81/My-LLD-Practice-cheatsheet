package com.lld.movie_ticket_booking_system.exceptions;

public class SeatNotAvailableException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public SeatNotAvailableException(String message) {
    super(message);
  }
}
