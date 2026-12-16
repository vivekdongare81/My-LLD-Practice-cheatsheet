package com.lld.ride_sharing_system.matching;

import java.util.List;

import com.lld.ride_sharing_system.Driver;
import com.lld.ride_sharing_system.Location;

// orders candidates, best first; the service then tries to claim them one by one
public interface MatchingStrategy {
  List<Driver> rank(Location pickup, List<Driver> candidates);
}
