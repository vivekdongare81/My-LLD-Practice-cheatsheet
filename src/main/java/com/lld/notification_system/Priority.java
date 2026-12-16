package com.lld.notification_system;

public enum Priority {
  HIGH, // OTP, payment alerts - own executor, never waits behind bulk sends
  NORMAL
}
