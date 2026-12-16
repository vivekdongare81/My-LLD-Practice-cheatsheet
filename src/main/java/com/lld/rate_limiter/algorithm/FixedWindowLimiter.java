package com.lld.rate_limiter.algorithm;

import com.lld.rate_limiter.clock.TimeSource;

// One counter per aligned window [start, start + window).
// O(1) memory, but allows up to 2x limit around a window boundary.
public class FixedWindowLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final TimeSource clock;
  private long windowStart;
  private int count;

  public FixedWindowLimiter(int limit, long windowMillis, TimeSource clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
    this.windowStart = alignedStart(clock.nowMillis());
  }

  @Override
  public synchronized boolean tryAcquire() {
    long now = clock.nowMillis();
    if (now >= windowStart + windowMillis) {
      windowStart = alignedStart(now);
      count = 0;
    }
    if (count < limit) {
      count++;
      return true;
    }
    return false;
  }

  private long alignedStart(long now) {
    return now - (now % windowMillis);
  }
}
