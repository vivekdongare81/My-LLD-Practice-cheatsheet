package com.lld.key_value_store.clock;

public class SystemTimeSource implements TimeSource {

  @Override
  public long nowMillis() {
    return System.currentTimeMillis();
  }
}
