package com.lld.key_value_store;

import java.time.Duration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

import com.lld.key_value_store.clock.SystemTimeSource;
import com.lld.key_value_store.clock.TimeSource;
import com.lld.key_value_store.eviction.EvictionPolicy;
import com.lld.key_value_store.eviction.LRUEvictionPolicy;

// In-memory store with TTL, capacity and a pluggable eviction policy.
// One lock guards map + policy together: every get changes the policy order,
// so a read is also a write and a read-write lock would not help.
public class KeyValueStore<K, V> implements AutoCloseable {
  private final int capacity;
  private final Map<K, StoreEntry<V>> data;
  private final EvictionPolicy<K> evictionPolicy;
  private final TimeSource clock;
  private final long sweepIntervalMillis;
  private final StoreStats stats = new StoreStats();
  private final ReentrantLock lock = new ReentrantLock();
  private final ScheduledExecutorService sweeper;
  private volatile boolean closed;

  private KeyValueStore(Builder<K, V> builder) {
    this.capacity = builder.capacity;
    this.data = new HashMap<>(capacity);
    this.evictionPolicy = builder.evictionPolicy;
    this.clock = builder.clock;
    this.sweepIntervalMillis = builder.sweepIntervalMillis;
    // daemon thread - never keeps the JVM alive
    this.sweeper = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "kv-sweeper");
      t.setDaemon(true);
      return t;
    });
  }

  // started after construction so 'this' never escapes a half built object
  private void startSweeper() {
    sweeper.scheduleAtFixedRate(this::sweepExpired, sweepIntervalMillis, sweepIntervalMillis,
        TimeUnit.MILLISECONDS);
  }

  public void put(K key, V value) {
    putEntry(key, value, StoreEntry.NO_EXPIRY);
  }

  public void put(K key, V value, Duration ttl) {
    if (ttl == null || ttl.isZero() || ttl.isNegative()) {
      throw new IllegalArgumentException("ttl must be positive");
    }
    putEntry(key, value, clock.nowMillis() + ttl.toMillis());
  }

  public Optional<V> get(K key) {
    requireKey(key);
    lock.lock();
    try {
      ensureOpen();
      StoreEntry<V> entry = data.get(key);
      if (entry == null) {
        stats.recordMiss();
        return Optional.empty();
      }
      if (entry.isExpired(clock.nowMillis())) {
        // lazy expiry - gone on read even if the sweeper has not run yet
        removeKey(key);
        stats.recordExpiration();
        stats.recordMiss();
        return Optional.empty();
      }
      evictionPolicy.onAccess(key);
      stats.recordHit();
      return Optional.of(entry.getValue());
    } finally {
      lock.unlock();
    }
  }

  public boolean delete(K key) {
    requireKey(key);
    lock.lock();
    try {
      ensureOpen();
      return removeKey(key) != null;
    } finally {
      lock.unlock();
    }
  }

  // stored entries; can include expired keys until they are read or swept
  public int size() {
    lock.lock();
    try {
      return data.size();
    } finally {
      lock.unlock();
    }
  }

  public StoreStats getStats() {
    return stats;
  }

  @Override
  public void close() {
    lock.lock();
    try {
      closed = true;
      data.clear();
    } finally {
      lock.unlock();
    }
    sweeper.shutdownNow();
  }

  // ------- internals, all called with the lock held (sweepExpired takes it itself)

  private void putEntry(K key, V value, long expiresAtMillis) {
    requireKey(key);
    if (value == null) {
      throw new IllegalArgumentException("value is required");
    }
    lock.lock();
    try {
      ensureOpen();
      StoreEntry<V> entry = new StoreEntry<>(value, expiresAtMillis);
      if (data.containsKey(key)) {
        data.put(key, entry); // overwrite also resets the ttl
        evictionPolicy.onAccess(key);
        return;
      }
      if (data.size() >= capacity) {
        evictOne();
      }
      data.put(key, entry);
      evictionPolicy.onPut(key);
    } finally {
      lock.unlock();
    }
  }

  private void evictOne() {
    evictionPolicy.evict().ifPresent(victim -> {
      data.remove(victim);
      stats.recordEviction();
    });
  }

  private StoreEntry<V> removeKey(K key) {
    StoreEntry<V> removed = data.remove(key);
    if (removed != null) {
      evictionPolicy.onRemove(key);
    }
    return removed;
  }

  // background sweep - removes expired keys nobody reads. Full scan: fine for a small store
  int sweepExpired() {
    lock.lock();
    try {
      if (closed) {
        return 0;
      }
      long now = clock.nowMillis();
      int removed = 0;
      Iterator<Map.Entry<K, StoreEntry<V>>> it = data.entrySet().iterator();
      while (it.hasNext()) {
        Map.Entry<K, StoreEntry<V>> e = it.next();
        if (e.getValue().isExpired(now)) {
          it.remove();
          evictionPolicy.onRemove(e.getKey());
          stats.recordExpiration();
          removed++;
        }
      }
      return removed;
    } finally {
      lock.unlock();
    }
  }

  private void requireKey(K key) {
    if (key == null) {
      throw new IllegalArgumentException("key is required");
    }
  }

  private void ensureOpen() {
    if (closed) {
      throw new StoreClosedException();
    }
  }

  // ------- BUILDER - optional settings with sensible defaults

  public static class Builder<K, V> {
    private int capacity = 1000;
    private EvictionPolicy<K> evictionPolicy = new LRUEvictionPolicy<>();
    private TimeSource clock = new SystemTimeSource();
    private long sweepIntervalMillis = 1000;

    public Builder<K, V> capacity(int capacity) {
      this.capacity = capacity;
      return this;
    }

    public Builder<K, V> evictionPolicy(EvictionPolicy<K> evictionPolicy) {
      this.evictionPolicy = evictionPolicy;
      return this;
    }

    public Builder<K, V> clock(TimeSource clock) {
      this.clock = clock;
      return this;
    }

    public Builder<K, V> sweepIntervalMillis(long sweepIntervalMillis) {
      this.sweepIntervalMillis = sweepIntervalMillis;
      return this;
    }

    public KeyValueStore<K, V> build() {
      if (capacity <= 0 || sweepIntervalMillis <= 0) {
        throw new IllegalArgumentException("capacity and sweep interval must be positive");
      }
      if (evictionPolicy == null || clock == null) {
        throw new IllegalArgumentException("eviction policy and clock are required");
      }
      KeyValueStore<K, V> store = new KeyValueStore<>(this);
      store.startSweeper();
      return store;
    }
  }
}
