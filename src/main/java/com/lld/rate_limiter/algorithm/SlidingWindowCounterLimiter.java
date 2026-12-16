package com.lld.rate_limiter.algorithm;

import com.lld.rate_limiter.clock.TimeSource;

// Two counters (previous + current window). Estimate =
// previous * (part of previous window still inside the sliding window) + current.
// O(1) memory and no boundary burst, at the cost of being approximate.
public class SlidingWindowCounterLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final TimeSource clock;
  private long currentWindowStart;
  private int currentCount;
  private int previousCount;

  public SlidingWindowCounterLimiter(int limit, long windowMillis, TimeSource clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
    this.currentWindowStart = alignedStart(clock.nowMillis());
  }

  @Override
  public synchronized boolean tryAcquire() {
    long now = clock.nowMillis();
    roll(now);
    double previousWeight = (double) (windowMillis - (now - currentWindowStart)) / windowMillis;
    double estimated = previousCount * previousWeight + currentCount;
    if (estimated < limit) {
      currentCount++;
      return true;
    }
    return false;
  }

  private void roll(long now) {
    if (now < currentWindowStart + windowMillis) {
      return;
    }
    // if more than one full window passed, the previous window had no requests
    boolean skippedWindow = now >= currentWindowStart + 2 * windowMillis;
    previousCount = skippedWindow ? 0 : currentCount;
    currentCount = 0;
    currentWindowStart = alignedStart(now);
  }

  private long alignedStart(long now) {
    return now - (now % windowMillis);
  }
}
