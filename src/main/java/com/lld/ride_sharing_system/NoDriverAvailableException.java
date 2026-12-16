package com.lld.ride_sharing_system;

public class NoDriverAvailableException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public NoDriverAvailableException(String message) {
    super(message);
  }
}
