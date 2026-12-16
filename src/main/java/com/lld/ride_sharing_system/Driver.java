package com.lld.ride_sharing_system;

import java.util.concurrent.atomic.AtomicReference;

public class Driver {
  private final String id;
  private final String name;
  private final double rating;
  private volatile Location location;
  private final AtomicReference<DriverStatus> status = new AtomicReference<>(DriverStatus.AVAILABLE);

  public Driver(String id, String name, double rating, Location location) {
    this.id = id;
    this.name = name;
    this.rating = rating;
    this.location = location;
  }

  // compare-and-set: only one trip can flip AVAILABLE -> BUSY
  public boolean tryAssign() {
    return status.compareAndSet(DriverStatus.AVAILABLE, DriverStatus.BUSY);
  }

  public void release() {
    status.set(DriverStatus.AVAILABLE);
  }

  public boolean isAvailable() {
    return status.get() == DriverStatus.AVAILABLE;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public double getRating() {
    return rating;
  }

  public Location getLocation() {
    return location;
  }

  public void setLocation(Location location) {
    this.location = location;
  }
}
