package com.lld.movie_ticket_booking_system.pricing;

import com.lld.movie_ticket_booking_system.Seat;
import com.lld.movie_ticket_booking_system.Show;

public interface PricingStrategy {
  double priceFor(Show show, Seat seat);
}
