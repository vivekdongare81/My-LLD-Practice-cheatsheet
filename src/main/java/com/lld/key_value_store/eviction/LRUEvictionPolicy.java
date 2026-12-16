package com.lld.key_value_store.eviction;

import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Optional;

// LinkedHashSet keeps insertion order: first = least recently used, last = most recent.
// All operations O(1).
public class LRUEvictionPolicy<K> implements EvictionPolicy<K> {
  private final LinkedHashSet<K> order = new LinkedHashSet<>();

  @Override
  public void onPut(K key) {
    order.add(key);
  }

  @Override
  public void onAccess(K key) {
    // re-insert moves the key to the most recent end
    order.remove(key);
    order.add(key);
  }

  @Override
  public void onRemove(K key) {
    order.remove(key);
  }

  @Override
  public Optional<K> evict() {
    Iterator<K> it = order.iterator();
    if (!it.hasNext()) {
      return Optional.empty();
    }
    K victim = it.next();
    it.remove();
    return Optional.of(victim);
  }
}
