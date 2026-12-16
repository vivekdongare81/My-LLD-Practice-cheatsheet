package com.lld.ride_sharing_system.fare;

// base + per km, times the surge multiplier (1.0 = no surge)
public class SurgeFareStrategy implements FareStrategy {
  private static final double BASE_FARE = 50;
  private static final double PER_KM = 12;
  private final double surgeMultiplier;

  public SurgeFareStrategy(double surgeMultiplier) {
    this.surgeMultiplier = surgeMultiplier;
  }

  @Override
  public double calculate(double distanceKm) {
    return (BASE_FARE + PER_KM * distanceKm) * surgeMultiplier;
  }
}
