package com.lld.ride_sharing_system.matching;

import java.util.Comparator;
import java.util.List;

import com.lld.ride_sharing_system.Driver;
import com.lld.ride_sharing_system.Location;

public class BestRatedDriverStrategy implements MatchingStrategy {

  @Override
  public List<Driver> rank(Location pickup, List<Driver> candidates) {
    return candidates.stream()
        .sorted(Comparator.comparingDouble(Driver::getRating).reversed())
        .toList();
  }
}
