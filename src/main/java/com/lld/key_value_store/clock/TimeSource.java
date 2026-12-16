package com.lld.key_value_store.clock;

// Injected everywhere time matters, so tests and the demo can move time instantly
public interface TimeSource {
  long nowMillis();
}
