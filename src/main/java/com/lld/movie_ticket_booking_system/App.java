package com.lld.movie_ticket_booking_system;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.movie_ticket_booking_system.exceptions.SeatNotAvailableException;
import com.lld.movie_ticket_booking_system.payment.UpiPayment;

public class App {
  public static void main(String[] args) throws InterruptedException {
    MovieBookingService service = MovieBookingService.getInstance();
    service.addObserver((show, seatIds) -> System.out.println("  [seat alert] " + seatIds + " free again in " + show.getId()));

    // ------- CREATE THEATER, MOVIE, SHOWS
    Theater theater = new Theater("Central Talkies", "Bangalore");
    Movie movie = new Movie("M1", "Monsoon Nights");
    service.addShow(new Show("SH1", movie, theater, LocalDateTime.of(2026, 12, 16, 18, 0), createSeats())); // Wednesday
    service.addShow(new Show("SH2", movie, theater, LocalDateTime.of(2026, 12, 19, 18, 0), createSeats())); // Saturday
    User asha = new User("U1", "Asha");
    User ravi = new User("U2", "Ravi");
    User meera = new User("U3", "Meera");

    // ------- SEARCH SHOWS
    for (Show show : service.searchShows("Bangalore", "Monsoon Nights")) {
      System.out.println("Show " + show.getId() + " at " + show.getTheater().getName() + " " + show.getStartTime());
    }

    // ------- HOLD -> CONFIRM + PAY (weekday vs weekend price)
    Booking weekday = service.holdSeats(asha, "SH1", List.of("B1", "B2"));
    service.confirmBooking(weekday.getId(), new UpiPayment("asha@upi"));
    Booking weekend = service.holdSeats(asha, "SH2", List.of("B1", "B2"));
    service.confirmBooking(weekend.getId(), new UpiPayment("asha@upi"));

    // ------- CANCEL BOOKING
    service.cancelBooking(weekend.getId());
    System.out.println("SH2 free seats: " + service.getShow("SH2").getAvailableSeatIds());

    // ------- CONCURRENCY: 3 users race for the same seats
    AtomicInteger wins = new AtomicInteger();
    List<Thread> threads = new ArrayList<>();
    for (User user : List.of(asha, ravi, meera)) {
      threads.add(new Thread(() -> {
        try {
          Booking b = service.holdSeats(user, "SH1", List.of("A1", "A2"));
          service.confirmBooking(b.getId(), new UpiPayment(user.getName() + "@upi"));
          wins.incrementAndGet();
        } catch (SeatNotAvailableException e) {
          System.out.println("  " + user.getName() + " lost: " + e.getMessage());
        }
      }));
    }
    threads.forEach(Thread::start);
    for (Thread t : threads) {
      t.join();
    }
    System.out.println("Race for A1,A2 -> bookings won: " + wins.get() + " (expected 1)");

    // ------- HOLD EXPIRY (short real timeout)
    service.setHoldTimeout(Duration.ofMillis(200));
    Booking raviHold = service.holdSeats(ravi, "SH1", List.of("A3", "A4")); // Ravi never pays
    Thread.sleep(300);
    Booking meeraBooking = service.holdSeats(meera, "SH1", List.of("A3", "A4"));
    service.confirmBooking(meeraBooking.getId(), new UpiPayment("meera@upi"));
    try {
      service.confirmBooking(raviHold.getId(), new UpiPayment("ravi@upi"));
    } catch (IllegalStateException e) {
      System.out.println("Ravi pays late: " + e.getMessage() + " -> " + raviHold.getStatus());
    }
  }

  private static List<Seat> createSeats() {
    List<Seat> seats = new ArrayList<>();
    for (int i = 1; i <= 4; i++) {
      seats.add(new Seat("A" + i, SeatType.REGULAR));
    }
    for (int i = 1; i <= 4; i++) {
      seats.add(new Seat("B" + i, SeatType.PREMIUM));
    }
    return seats;
  }
}
