package com.lld.food_delivery_system;

public record Location(double x, double y) {

  public double distanceTo(Location other) {
    return Math.hypot(x - other.x, y - other.y);
  }
}
