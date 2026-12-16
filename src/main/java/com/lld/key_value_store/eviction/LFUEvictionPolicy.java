package com.lld.key_value_store.eviction;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;

// O(1) LFU: key -> frequency, frequency -> keys in LRU order (ties go to the oldest key).
public class LFUEvictionPolicy<K> implements EvictionPolicy<K> {
  private final Map<K, Integer> frequencies = new HashMap<>();
  private final Map<Integer, LinkedHashSet<K>> buckets = new HashMap<>();
  private int minFrequency;

  @Override
  public void onPut(K key) {
    frequencies.put(key, 1);
    buckets.computeIfAbsent(1, f -> new LinkedHashSet<>()).add(key);
    minFrequency = 1;
  }

  @Override
  public void onAccess(K key) {
    Integer freq = frequencies.get(key);
    if (freq == null) {
      return;
    }
    removeFromBucket(key, freq);
    if (minFrequency == freq && !buckets.containsKey(freq)) {
      minFrequency = freq + 1;
    }
    frequencies.put(key, freq + 1);
    buckets.computeIfAbsent(freq + 1, f -> new LinkedHashSet<>()).add(key);
  }

  @Override
  public void onRemove(K key) {
    Integer freq = frequencies.remove(key);
    if (freq != null) {
      removeFromBucket(key, freq);
    }
  }

  @Override
  public Optional<K> evict() {
    if (frequencies.isEmpty()) {
      return Optional.empty();
    }
    // minFrequency can be stale after onRemove(); fix it only when needed
    if (!buckets.containsKey(minFrequency)) {
      minFrequency = Collections.min(buckets.keySet());
    }
    K victim = buckets.get(minFrequency).iterator().next();
    onRemove(victim);
    return Optional.of(victim);
  }

  private void removeFromBucket(K key, int freq) {
    LinkedHashSet<K> bucket = buckets.get(freq);
    bucket.remove(key);
    if (bucket.isEmpty()) {
      buckets.remove(freq);
    }
  }
}
