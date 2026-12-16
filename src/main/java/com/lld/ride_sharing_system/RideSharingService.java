package com.lld.ride_sharing_system;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.ride_sharing_system.fare.FareStrategy;
import com.lld.ride_sharing_system.fare.SurgeFareStrategy;
import com.lld.ride_sharing_system.matching.MatchingStrategy;
import com.lld.ride_sharing_system.matching.NearestDriverStrategy;

// Double Lock SINGLETON
public class RideSharingService {
  private static volatile RideSharingService instance;
  private final Map<String, Rider> riders = new ConcurrentHashMap<>();
  private final Map<String, Driver> drivers = new ConcurrentHashMap<>();
  private final Map<String, Trip> trips = new ConcurrentHashMap<>();
  private final GridIndex gridIndex = new GridIndex();
  private final List<TripObserver> observers = new CopyOnWriteArrayList<>();
  private final AtomicInteger tripCounter = new AtomicInteger();
  private volatile MatchingStrategy matchingStrategy = new NearestDriverStrategy();
  private volatile FareStrategy fareStrategy = new SurgeFareStrategy(1.0);

  private RideSharingService() {
  }

  public static RideSharingService getInstance() {
    if (instance == null) {
      synchronized (RideSharingService.class) {
        if (instance == null) {
          instance = new RideSharingService();
        }
      }
    }
    return instance;
  }

  public void registerRider(Rider rider) {
    riders.put(rider.getId(), rider);
  }

  public void registerDriver(Driver driver) {
    drivers.put(driver.getId(), driver);
    gridIndex.add(driver.getId(), driver.getLocation());
  }

  public void updateDriverLocation(String driverId, Location location) {
    Driver driver = find(drivers, driverId, "driver");
    gridIndex.move(driverId, driver.getLocation(), location);
    driver.setLocation(location);
  }

  public Trip requestRide(String riderId, Location source, Location destination) {
    Rider rider = find(riders, riderId, "rider");
    Trip trip = new Trip("TRIP-" + tripCounter.incrementAndGet(), rider, source, destination);
    List<Driver> candidates = gridIndex.nearby(source).stream()
        .map(drivers::get)
        .filter(Objects::nonNull)
        .filter(Driver::isAvailable)
        .toList();
    // the strategy only ranks; the CAS on the driver decides who really gets him
    for (Driver driver : matchingStrategy.rank(source, candidates)) {
      if (driver.tryAssign()) {
        trip.assignDriver(driver);
        trips.put(trip.getId(), trip);
        notifyObservers(trip);
        return trip;
      }
    }
    throw new NoDriverAvailableException("No driver available near " + source + " for " + rider.getName());
  }

  public void startTrip(String tripId) {
    Trip trip = find(trips, tripId, "trip");
    trip.moveTo(TripStatus.IN_PROGRESS);
    notifyObservers(trip);
  }

  public double completeTrip(String tripId) {
    Trip trip = find(trips, tripId, "trip");
    trip.moveTo(TripStatus.COMPLETED); // throws if the trip never started
    trip.setFare(fareStrategy.calculate(trip.distanceKm()));
    updateDriverLocation(trip.getDriver().getId(), trip.getDestination());
    trip.getDriver().release();
    notifyObservers(trip);
    return trip.getFare();
  }

  public void cancelTrip(String tripId) {
    Trip trip = find(trips, tripId, "trip");
    trip.moveTo(TripStatus.CANCELLED); // throws once the trip is IN_PROGRESS
    trip.getDriver().release();
    notifyObservers(trip);
  }

  public void addObserver(TripObserver observer) {
    observers.add(observer);
  }

  private void notifyObservers(Trip trip) {
    observers.forEach(o -> o.onTripUpdate(trip));
  }

  private static <T> T find(Map<String, T> map, String id, String what) {
    T value = map.get(id);
    if (value == null) {
      throw new IllegalArgumentException("Unknown " + what + " " + id);
    }
    return value;
  }

  public void setMatchingStrategy(MatchingStrategy matchingStrategy) {
    this.matchingStrategy = matchingStrategy;
  }

  public void setFareStrategy(FareStrategy fareStrategy) {
    this.fareStrategy = fareStrategy;
  }
}
