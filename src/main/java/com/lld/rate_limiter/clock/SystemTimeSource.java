package com.lld.rate_limiter.clock;

public class SystemTimeSource implements TimeSource {

  @Override
  public long nowMillis() {
    return System.currentTimeMillis();
  }
}
