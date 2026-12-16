package com.lld.movie_ticket_booking_system;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Show {
  private final String id;
  private final Movie movie;
  private final Theater theater;
  private final LocalDateTime startTime;
  private final Map<String, Seat> seats = new LinkedHashMap<>(); // fixed after creation

  public Show(String id, Movie movie, Theater theater, LocalDateTime startTime, List<Seat> seatList) {
    this.id = id;
    this.movie = movie;
    this.theater = theater;
    this.startTime = startTime;
    seatList.forEach(seat -> seats.put(seat.getId(), seat));
  }

  public Seat getSeat(String seatId) {
    Seat seat = seats.get(seatId);
    if (seat == null) {
      throw new IllegalArgumentException("No seat " + seatId + " in show " + id);
    }
    return seat;
  }

  public List<String> getAvailableSeatIds() {
    return seats.values().stream().filter(Seat::isAvailable).map(Seat::getId).toList();
  }

  public String getId() {
    return id;
  }

  public Movie getMovie() {
    return movie;
  }

  public Theater getTheater() {
    return theater;
  }

  public LocalDateTime getStartTime() {
    return startTime;
  }
}
