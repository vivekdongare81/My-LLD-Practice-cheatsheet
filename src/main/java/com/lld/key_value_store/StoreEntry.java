package com.lld.key_value_store;

// Immutable - an overwrite replaces the whole entry, so readers never see half an update
public class StoreEntry<V> {
  static final long NO_EXPIRY = Long.MAX_VALUE;

  private final V value;
  private final long expiresAtMillis;

  StoreEntry(V value, long expiresAtMillis) {
    this.value = value;
    this.expiresAtMillis = expiresAtMillis;
  }

  boolean isExpired(long nowMillis) {
    return nowMillis >= expiresAtMillis;
  }

  public V getValue() {
    return value;
  }

  public long getExpiresAtMillis() {
    return expiresAtMillis;
  }
}
