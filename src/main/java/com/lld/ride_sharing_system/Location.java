package com.lld.ride_sharing_system;

// small immutable value, so a record
public record Location(double lat, double lon) {

  // flat approximation, fine inside one city: 1 degree ~ 111 km
  public double distanceKm(Location other) {
    double dLat = lat - other.lat;
    double dLon = lon - other.lon;
    return Math.sqrt(dLat * dLat + dLon * dLon) * 111;
  }
}
