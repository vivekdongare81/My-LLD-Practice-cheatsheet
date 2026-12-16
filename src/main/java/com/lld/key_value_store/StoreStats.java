package com.lld.key_value_store;

import java.util.concurrent.atomic.LongAdder;

// LongAdder - many threads increment, rarely read; cheaper than AtomicLong under contention
public class StoreStats {
  private final LongAdder hits = new LongAdder();
  private final LongAdder misses = new LongAdder();
  private final LongAdder evictions = new LongAdder();
  private final LongAdder expirations = new LongAdder();

  void recordHit() {
    hits.increment();
  }

  void recordMiss() {
    misses.increment();
  }

  void recordEviction() {
    evictions.increment();
  }

  void recordExpiration() {
    expirations.increment();
  }

  public long getHits() {
    return hits.sum();
  }

  public long getMisses() {
    return misses.sum();
  }

  public long getEvictions() {
    return evictions.sum();
  }

  public long getExpirations() {
    return expirations.sum();
  }

  public double hitRate() {
    long total = getHits() + getMisses();
    return total == 0 ? 0 : (double) getHits() / total;
  }

  @Override
  public String toString() {
    return String.format("hits=%d misses=%d hitRate=%.2f evictions=%d expirations=%d",
        getHits(), getMisses(), hitRate(), getEvictions(), getExpirations());
  }
}
