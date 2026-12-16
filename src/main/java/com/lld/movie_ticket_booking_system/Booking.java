package com.lld.movie_ticket_booking_system;

import java.util.List;

public class Booking {
  private final String id;
  private final User user;
  private final Show show;
  private final List<Seat> seats;
  private final double totalPrice;
  private volatile BookingStatus status = BookingStatus.PENDING; // changed under synchronized(booking)

  public Booking(String id, User user, Show show, List<Seat> seats, double totalPrice) {
    this.id = id;
    this.user = user;
    this.show = show;
    this.seats = List.copyOf(seats);
    this.totalPrice = totalPrice;
  }

  public void releaseSeats() {
    seats.forEach(seat -> seat.release(id));
  }

  public List<String> getSeatIds() {
    return seats.stream().map(Seat::getId).toList();
  }

  public void setStatus(BookingStatus status) {
    this.status = status;
  }

  public BookingStatus getStatus() {
    return status;
  }

  public String getId() {
    return id;
  }

  public Show getShow() {
    return show;
  }

  public List<Seat> getSeats() {
    return seats;
  }

  public double getTotalPrice() {
    return totalPrice;
  }
}
