package com.lld.ride_sharing_system;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.ride_sharing_system.fare.SurgeFareStrategy;
import com.lld.ride_sharing_system.matching.BestRatedDriverStrategy;

public class App {
  public static void main(String[] args) throws InterruptedException {
    RideSharingService service = RideSharingService.getInstance();
    service.addObserver(trip -> System.out.println("  [trip " + trip.getId() + "] " + trip.getStatus()
        + ", rider " + trip.getRider().getName() + ", driver " + trip.getDriver().getName()));

    // ------- REGISTER DRIVERS AND RIDERS
    Location home = new Location(12.9716, 77.5946);
    service.registerDriver(new Driver("D1", "Kumar", 4.2, new Location(12.9720, 77.5950))); // closest
    service.registerDriver(new Driver("D2", "Imran", 4.9, new Location(12.9750, 77.5990))); // best rated
    service.registerDriver(new Driver("D3", "Joseph", 4.5, new Location(12.9690, 77.5900)));
    for (int i = 1; i <= 5; i++) {
      service.registerRider(new Rider("R" + i, "Rider" + i));
    }

    // ------- REQUEST RIDE (nearest driver)
    Trip trip = service.requestRide("R1", home, new Location(13.0100, 77.6400));

    // ------- ILLEGAL TRANSITION: complete before start
    try {
      service.completeTrip(trip.getId());
    } catch (IllegalStateException e) {
      System.out.println("Rejected: " + e.getMessage());
    }

    // ------- START -> COMPLETE with 1.5x surge
    service.setFareStrategy(new SurgeFareStrategy(1.5));
    service.startTrip(trip.getId());
    System.out.printf("Fare for %.1f km: %.2f%n", trip.distanceKm(), service.completeTrip(trip.getId()));
    service.updateDriverLocation("D1", new Location(12.9720, 77.5950)); // Kumar drives back
    service.setFareStrategy(new SurgeFareStrategy(1.0));

    // ------- BEST RATED STRATEGY + CANCEL
    service.setMatchingStrategy(new BestRatedDriverStrategy());
    Trip trip2 = service.requestRide("R2", home, new Location(12.9900, 77.6100));
    service.cancelTrip(trip2.getId());

    // ------- CONCURRENCY: 5 riders request at once, only 3 drivers
    System.out.println("\n--- 5 riders, 3 drivers, same moment");
    ExecutorService pool = Executors.newFixedThreadPool(5);
    CountDownLatch start = new CountDownLatch(1);
    Set<String> matchedDrivers = ConcurrentHashMap.newKeySet();
    AtomicInteger noDriver = new AtomicInteger();
    for (String riderId : List.of("R1", "R2", "R3", "R4", "R5")) {
      pool.submit(() -> {
        try {
          start.await();
          matchedDrivers.add(service.requestRide(riderId, home, new Location(12.9800, 77.6000)).getDriver().getId());
        } catch (NoDriverAvailableException e) {
          noDriver.incrementAndGet();
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      });
    }
    start.countDown();
    pool.shutdown();
    pool.awaitTermination(5, TimeUnit.SECONDS);
    System.out.println("Distinct drivers matched: " + matchedDrivers.size() + " (expected 3), no driver: "
        + noDriver.get() + " (expected 2)");
  }
}
