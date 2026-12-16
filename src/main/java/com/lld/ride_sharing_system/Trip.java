package com.lld.ride_sharing_system;

public class Trip {
  private final String id;
  private final Rider rider;
  private final Location source;
  private final Location destination;
  private Driver driver;
  private TripStatus status = TripStatus.REQUESTED;
  private double fare;

  public Trip(String id, Rider rider, Location source, Location destination) {
    this.id = id;
    this.rider = rider;
    this.source = source;
    this.destination = destination;
  }

  // synchronized so start / cancel / complete on the same trip can't interleave
  public synchronized void moveTo(TripStatus next) {
    if (!status.canMoveTo(next)) {
      throw new IllegalStateException("Trip " + id + " can not go " + status + " -> " + next);
    }
    status = next;
  }

  public synchronized void assignDriver(Driver driver) {
    moveTo(TripStatus.ACCEPTED);
    this.driver = driver;
  }

  public double distanceKm() {
    return source.distanceKm(destination);
  }

  public synchronized TripStatus getStatus() {
    return status;
  }

  public synchronized Driver getDriver() {
    return driver;
  }

  public synchronized double getFare() {
    return fare;
  }

  public synchronized void setFare(double fare) {
    this.fare = fare;
  }

  public String getId() {
    return id;
  }

  public Rider getRider() {
    return rider;
  }

  public Location getDestination() {
    return destination;
  }
}
