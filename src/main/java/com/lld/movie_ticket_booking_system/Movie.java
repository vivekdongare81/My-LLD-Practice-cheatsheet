package com.lld.movie_ticket_booking_system;

public class Movie {
  private final String id;
  private final String title;

  public Movie(String id, String title) {
    this.id = id;
    this.title = title;
  }

  public String getTitle() {
    return title;
  }
}
