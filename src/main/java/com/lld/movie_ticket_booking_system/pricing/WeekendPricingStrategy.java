package com.lld.movie_ticket_booking_system.pricing;

import java.time.DayOfWeek;

import com.lld.movie_ticket_booking_system.Seat;
import com.lld.movie_ticket_booking_system.SeatType;
import com.lld.movie_ticket_booking_system.Show;

// price by seat type, 25% more for Saturday/Sunday shows
public class WeekendPricingStrategy implements PricingStrategy {
  private static final double WEEKEND_MULTIPLIER = 1.25;

  @Override
  public double priceFor(Show show, Seat seat) {
    double base = seat.getType() == SeatType.PREMIUM ? 300 : 200;
    DayOfWeek day = show.getStartTime().getDayOfWeek();
    boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    return weekend ? base * WEEKEND_MULTIPLIER : base;
  }
}
