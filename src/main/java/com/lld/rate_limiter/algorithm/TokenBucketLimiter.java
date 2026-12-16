package com.lld.rate_limiter.algorithm;

import com.lld.rate_limiter.clock.TimeSource;

// Bucket starts full, refills continuously, each request takes one token.
// Allows short bursts up to capacity, then a steady rate.
public class TokenBucketLimiter implements RateLimiter {
  private final int capacity;
  private final double refillPerMilli;
  private final TimeSource clock;
  private double tokens;
  private long lastRefillMillis;

  public TokenBucketLimiter(int capacity, double refillPerSecond, TimeSource clock) {
    this.capacity = capacity;
    this.refillPerMilli = refillPerSecond / 1000.0;
    this.clock = clock;
    this.tokens = capacity;
    this.lastRefillMillis = clock.nowMillis();
  }

  @Override
  public synchronized boolean tryAcquire() {
    refill();
    if (tokens >= 1) {
      tokens -= 1;
      return true;
    }
    return false;
  }

  // lazy refill - no background thread, tokens are computed from elapsed time
  private void refill() {
    long now = clock.nowMillis();
    long elapsed = now - lastRefillMillis;
    if (elapsed > 0) {
      tokens = Math.min(capacity, tokens + elapsed * refillPerMilli);
      lastRefillMillis = now;
    }
  }
}
