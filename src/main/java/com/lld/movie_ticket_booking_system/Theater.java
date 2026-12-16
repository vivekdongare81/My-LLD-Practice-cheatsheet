package com.lld.movie_ticket_booking_system;

public class Theater {
  private final String name;
  private final String city;

  public Theater(String name, String city) {
    this.name = name;
    this.city = city;
  }

  public String getName() {
    return name;
  }

  public String getCity() {
    return city;
  }
}
