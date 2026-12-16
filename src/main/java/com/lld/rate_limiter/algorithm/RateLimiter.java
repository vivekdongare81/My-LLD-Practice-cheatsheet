package com.lld.rate_limiter.algorithm;

// STRATEGY - one instance per client key, each impl guards its own state
public interface RateLimiter {
  boolean tryAcquire();
}
