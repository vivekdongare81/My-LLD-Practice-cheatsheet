package com.lld.movie_ticket_booking_system;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.movie_ticket_booking_system.exceptions.SeatNotAvailableException;
import com.lld.movie_ticket_booking_system.payment.PaymentStrategy;
import com.lld.movie_ticket_booking_system.pricing.PricingStrategy;
import com.lld.movie_ticket_booking_system.pricing.WeekendPricingStrategy;

// Double Lock SINGLETON
public class MovieBookingService {
  private static volatile MovieBookingService instance;
  private final Map<String, Show> shows = new ConcurrentHashMap<>();
  private final Map<String, Booking> bookings = new ConcurrentHashMap<>();
  private final List<SeatAvailabilityObserver> observers = new CopyOnWriteArrayList<>();
  private final AtomicInteger bookingCounter = new AtomicInteger();
  private final PricingStrategy pricingStrategy = new WeekendPricingStrategy();
  private volatile Duration holdTimeout = Duration.ofMinutes(5);

  private MovieBookingService() {
  }

  public static MovieBookingService getInstance() {
    if (instance == null) {
      synchronized (MovieBookingService.class) {
        if (instance == null) {
          instance = new MovieBookingService();
        }
      }
    }
    return instance;
  }

  public void addShow(Show show) {
    shows.put(show.getId(), show);
  }

  public List<Show> searchShows(String city, String movieTitle) {
    return shows.values().stream()
        .filter(s -> s.getTheater().getCity().equalsIgnoreCase(city))
        .filter(s -> s.getMovie().getTitle().equalsIgnoreCase(movieTitle))
        .sorted(Comparator.comparing(Show::getStartTime))
        .toList();
  }

  // ------- STEP 1: hold seats, all or nothing
  public Booking holdSeats(User user, String showId, List<String> seatIds) {
    Show show = getShow(showId);
    if (seatIds.isEmpty() || new HashSet<>(seatIds).size() != seatIds.size()) {
      throw new IllegalArgumentException("Pick at least one seat, no duplicates");
    }
    // same order for everyone, so two users can't each grab half
    List<Seat> seats = seatIds.stream().sorted().map(show::getSeat).toList();
    String bookingId = "BKG-" + bookingCounter.incrementAndGet();
    Instant expiresAt = Instant.now().plus(holdTimeout);

    List<Seat> held = new ArrayList<>();
    for (Seat seat : seats) {
      if (!seat.tryHold(bookingId, expiresAt)) {
        held.forEach(s -> s.release(bookingId)); // roll back the partial hold
        throw new SeatNotAvailableException("Seat " + seat.getId() + " is not available");
      }
      held.add(seat);
    }
    double total = seats.stream().mapToDouble(s -> pricingStrategy.priceFor(show, s)).sum();
    Booking booking = new Booking(bookingId, user, show, seats, total);
    bookings.put(bookingId, booking);
    return booking;
  }

  // ------- STEP 2: turn the hold into a booking, then pay
  public void confirmBooking(String bookingId, PaymentStrategy payment) {
    Booking booking = getBooking(bookingId);
    synchronized (booking) {
      if (booking.getStatus() != BookingStatus.PENDING) {
        throw new IllegalStateException(bookingId + " is " + booking.getStatus());
      }
      for (Seat seat : booking.getSeats()) {
        if (!seat.book(bookingId)) { // hold expired, seat may be someone else's now
          booking.releaseSeats();
          booking.setStatus(BookingStatus.EXPIRED);
          throw new IllegalStateException("Hold expired for " + bookingId);
        }
      }
      if (!payment.pay(bookingId, booking.getTotalPrice())) {
        booking.releaseSeats();
        booking.setStatus(BookingStatus.CANCELLED);
        throw new IllegalStateException("Payment failed for " + bookingId);
      }
      booking.setStatus(BookingStatus.CONFIRMED);
    }
  }

  public void cancelBooking(String bookingId) {
    Booking booking = getBooking(bookingId);
    synchronized (booking) {
      if (booking.getStatus() != BookingStatus.CONFIRMED) {
        throw new IllegalStateException(bookingId + " is " + booking.getStatus());
      }
      booking.releaseSeats();
      booking.setStatus(BookingStatus.CANCELLED);
    }
    observers.forEach(o -> o.onSeatsReleased(booking.getShow(), booking.getSeatIds()));
  }

  public void addObserver(SeatAvailabilityObserver observer) {
    observers.add(observer);
  }

  public void setHoldTimeout(Duration holdTimeout) {
    this.holdTimeout = holdTimeout;
  }

  public Show getShow(String showId) {
    Show show = shows.get(showId);
    if (show == null) {
      throw new IllegalArgumentException("Unknown show " + showId);
    }
    return show;
  }

  private Booking getBooking(String bookingId) {
    Booking booking = bookings.get(bookingId);
    if (booking == null) {
      throw new IllegalArgumentException("Unknown booking " + bookingId);
    }
    return booking;
  }
}
