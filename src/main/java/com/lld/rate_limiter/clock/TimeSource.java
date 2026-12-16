package com.lld.rate_limiter.clock;

// Injected everywhere time matters, so tests and the demo can move time instantly
public interface TimeSource {
  long nowMillis();
}
