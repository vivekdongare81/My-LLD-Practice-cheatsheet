package com.lld.key_value_store.clock;

import java.util.concurrent.atomic.AtomicLong;

// Test clock - time only moves when advance() is called
public class ManualTimeSource implements TimeSource {
  private final AtomicLong now;

  public ManualTimeSource(long startMillis) {
    this.now = new AtomicLong(startMillis);
  }

  public void advance(long millis) {
    if (millis < 0) {
      throw new IllegalArgumentException("Time cannot go backwards");
    }
    now.addAndGet(millis);
  }

  @Override
  public long nowMillis() {
    return now.get();
  }
}
