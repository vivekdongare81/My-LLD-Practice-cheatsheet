package com.lld.key_value_store;

import java.time.Duration;

import com.lld.key_value_store.clock.ManualTimeSource;
import com.lld.key_value_store.eviction.LFUEvictionPolicy;

public class App {
  public static void main(String[] args) throws InterruptedException {

    // ------- TTL: LAZY EXPIRY ON READ + BACKGROUND SWEEPER
    ManualTimeSource clock = new ManualTimeSource(0);
    KeyValueStore<String, String> sessions = new KeyValueStore.Builder<String, String>()
        .capacity(10).clock(clock).sweepIntervalMillis(50).build();
    sessions.put("session:1", "alice", Duration.ofSeconds(5));
    sessions.put("session:2", "bob", Duration.ofSeconds(10));
    sessions.put("config:theme", "dark");
    System.out.println("get session:1 -> " + sessions.get("session:1"));
    clock.advance(6000);
    System.out.println("+6s get session:1 -> " + sessions.get("session:1") + " (expired on read)");
    clock.advance(5000); // session:2 expires too, but nobody reads it
    Thread.sleep(150); // let the sweeper run
    System.out.println("+11s size=" + sessions.size() + " (sweeper removed session:2)");
    System.out.println("stats: " + sessions.getStats());
    sessions.close();
    try {
      sessions.get("config:theme");
    } catch (StoreClosedException e) {
      System.out.println("after close -> " + e.getMessage());
    }

    // ------- LRU EVICTION AT CAPACITY 3
    KeyValueStore<String, Integer> lru = new KeyValueStore.Builder<String, Integer>().capacity(3).build();
    lru.put("A", 1);
    lru.put("B", 2);
    lru.put("C", 3);
    lru.get("A"); // A becomes most recent, B is now least recent
    lru.put("D", 4);
    System.out.println("\nLRU: get B -> " + lru.get("B") + ", get A -> " + lru.get("A") + ", size=" + lru.size());
    lru.close();

    // ------- LFU EVICTION AT CAPACITY 3
    KeyValueStore<String, Integer> lfu = new KeyValueStore.Builder<String, Integer>()
        .capacity(3).evictionPolicy(new LFUEvictionPolicy<>()).build();
    lfu.put("A", 1);
    lfu.put("B", 2);
    lfu.put("C", 3);
    lfu.get("A");
    lfu.get("A");
    lfu.get("C"); // B is the only key never read
    lfu.put("D", 4);
    System.out.println("LFU: get B -> " + lfu.get("B") + ", get C -> " + lfu.get("C") + ", evictions="
        + lfu.getStats().getEvictions());
    lfu.close();
  }
}
