package com.lld.ride_sharing_system;

public enum TripStatus {
  REQUESTED,
  ACCEPTED,
  IN_PROGRESS,
  COMPLETED,
  CANCELLED;

  // allowed moves of the trip state machine
  public boolean canMoveTo(TripStatus next) {
    return switch (this) {
      case REQUESTED -> next == ACCEPTED || next == CANCELLED;
      case ACCEPTED -> next == IN_PROGRESS || next == CANCELLED;
      case IN_PROGRESS -> next == COMPLETED;
      case COMPLETED, CANCELLED -> false;
    };
  }
}
