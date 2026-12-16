package com.lld.rate_limiter.algorithm;

import com.lld.rate_limiter.clock.TimeSource;
import com.lld.rate_limiter.config.RateLimitConfig;

// FACTORY - config in, algorithm out. New algorithm = new enum value + one case here
public final class RateLimiterFactory {

  private RateLimiterFactory() {
  }

  public static RateLimiter create(RateLimitConfig config, TimeSource clock) {
    return switch (config.getType()) {
      case TOKEN_BUCKET -> new TokenBucketLimiter(config.getLimit(), config.getRefillPerSecond(), clock);
      case FIXED_WINDOW -> new FixedWindowLimiter(config.getLimit(), config.getWindowMillis(), clock);
      case SLIDING_WINDOW_LOG -> new SlidingWindowLogLimiter(config.getLimit(), config.getWindowMillis(), clock);
      case SLIDING_WINDOW_COUNTER -> new SlidingWindowCounterLimiter(config.getLimit(), config.getWindowMillis(), clock);
    };
  }
}
