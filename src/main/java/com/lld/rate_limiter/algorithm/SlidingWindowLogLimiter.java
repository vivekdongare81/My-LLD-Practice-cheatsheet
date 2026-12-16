package com.lld.rate_limiter.algorithm;

import java.util.ArrayDeque;
import java.util.Deque;

import com.lld.rate_limiter.clock.TimeSource;

// Keeps the timestamp of every accepted request in the last window.
// Exact, but memory grows with the limit (O(limit) per key).
public class SlidingWindowLogLimiter implements RateLimiter {
  private final int limit;
  private final long windowMillis;
  private final TimeSource clock;
  private final Deque<Long> log = new ArrayDeque<>();

  public SlidingWindowLogLimiter(int limit, long windowMillis, TimeSource clock) {
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.clock = clock;
  }

  @Override
  public synchronized boolean tryAcquire() {
    long now = clock.nowMillis();
    // drop timestamps that slid out of (now - window, now]
    while (!log.isEmpty() && log.peekFirst() <= now - windowMillis) {
      log.pollFirst();
    }
    if (log.size() < limit) {
      log.addLast(now);
      return true;
    }
    return false;
  }
}
