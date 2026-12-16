package com.lld.key_value_store.eviction;

import java.util.Optional;

// STRATEGY - decides which key leaves when the store is full.
// Not thread safe by itself; the store calls it under its lock.
public interface EvictionPolicy<K> {
  void onPut(K key); // new key inserted

  void onAccess(K key); // key read or overwritten

  void onRemove(K key); // key deleted or expired

  Optional<K> evict(); // pick a victim and stop tracking it
}
