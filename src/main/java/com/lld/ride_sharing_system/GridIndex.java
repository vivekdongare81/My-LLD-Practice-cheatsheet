package com.lld.ride_sharing_system;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// geohash-like index: the city is cut into ~1 km cells, a search looks at the 3x3 cells around a point
public class GridIndex {
  private static final double CELL_SIZE = 0.01; // degrees, ~1.1 km
  private final Map<String, Set<String>> driversByCell = new ConcurrentHashMap<>();

  public void add(String driverId, Location location) {
    driversByCell.computeIfAbsent(cellOf(location), k -> ConcurrentHashMap.newKeySet()).add(driverId);
  }

  public void move(String driverId, Location from, Location to) {
    driversByCell.getOrDefault(cellOf(from), Set.of()).remove(driverId);
    add(driverId, to);
  }

  public List<String> nearby(Location location) {
    long row = (long) Math.floor(location.lat() / CELL_SIZE);
    long col = (long) Math.floor(location.lon() / CELL_SIZE);
    List<String> ids = new ArrayList<>();
    for (long r = row - 1; r <= row + 1; r++) {
      for (long c = col - 1; c <= col + 1; c++) {
        ids.addAll(driversByCell.getOrDefault(r + ":" + c, Set.of()));
      }
    }
    return ids;
  }

  private String cellOf(Location location) {
    return (long) Math.floor(location.lat() / CELL_SIZE) + ":" + (long) Math.floor(location.lon() / CELL_SIZE);
  }
}
