package com.lld.movie_ticket_booking_system;

import java.util.List;

// told when held or booked seats go back to AVAILABLE
public interface SeatAvailabilityObserver {
  void onSeatsReleased(Show show, List<String> seatIds);
}
