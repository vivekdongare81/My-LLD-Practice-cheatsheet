package com.lld.rate_limiter.config;

// Immutable config - built through the static factories so each algorithm gets the fields it needs
public final class RateLimitConfig {
  private final AlgorithmType type;
  private final int limit; // max requests per window, or bucket capacity
  private final long windowMillis; // window algorithms only
  private final double refillPerSecond; // token bucket only

  private RateLimitConfig(AlgorithmType type, int limit, long windowMillis, double refillPerSecond) {
    if (limit <= 0) {
      throw new IllegalArgumentException("limit must be positive");
    }
    this.type = type;
    this.limit = limit;
    this.windowMillis = windowMillis;
    this.refillPerSecond = refillPerSecond;
  }

  public static RateLimitConfig tokenBucket(int capacity, double refillPerSecond) {
    if (refillPerSecond <= 0) {
      throw new IllegalArgumentException("refillPerSecond must be positive");
    }
    return new RateLimitConfig(AlgorithmType.TOKEN_BUCKET, capacity, 0, refillPerSecond);
  }

  public static RateLimitConfig fixedWindow(int limit, long windowMillis) {
    return window(AlgorithmType.FIXED_WINDOW, limit, windowMillis);
  }

  public static RateLimitConfig slidingWindowLog(int limit, long windowMillis) {
    return window(AlgorithmType.SLIDING_WINDOW_LOG, limit, windowMillis);
  }

  public static RateLimitConfig slidingWindowCounter(int limit, long windowMillis) {
    return window(AlgorithmType.SLIDING_WINDOW_COUNTER, limit, windowMillis);
  }

  private static RateLimitConfig window(AlgorithmType type, int limit, long windowMillis) {
    if (windowMillis <= 0) {
      throw new IllegalArgumentException("windowMillis must be positive");
    }
    return new RateLimitConfig(type, limit, windowMillis, 0);
  }

  // ------------------

  public AlgorithmType getType() {
    return type;
  }

  public int getLimit() {
    return limit;
  }

  public long getWindowMillis() {
    return windowMillis;
  }

  public double getRefillPerSecond() {
    return refillPerSecond;
  }

  @Override
  public String toString() {
    return type == AlgorithmType.TOKEN_BUCKET
        ? type + "(capacity=" + limit + ", refill=" + refillPerSecond + "/s)"
        : type + "(limit=" + limit + " per " + windowMillis + "ms)";
  }
}
