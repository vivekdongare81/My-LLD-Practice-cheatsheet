package com.lld.design_patterns.creational;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// SINGLETON - five ways to write one
public class SingletonDemo {

  // 1. Eager: created when the class loads. Thread-safe, not lazy.
  static class EagerConfig {
    private static final EagerConfig INSTANCE = new EagerConfig();
    private EagerConfig() {}
    static EagerConfig getInstance() { return INSTANCE; }
  }

  // 2. Lazy + synchronized method: thread-safe, but every call takes the lock.
  static class SyncConfig {
    private static SyncConfig instance;
    private SyncConfig() {}
    static synchronized SyncConfig getInstance() {
      if (instance == null) {
        instance = new SyncConfig();
      }
      return instance;
    }
  }

  // 3. Double-checked locking: lock only while creating. volatile is required.
  static class DclConfig {
    private static volatile DclConfig instance;
    static int created = 0;
    private DclConfig() { created++; }
    static DclConfig getInstance() {
      DclConfig local = instance;           // one volatile read on the fast path
      if (local == null) {                  // 1st check, no lock
        synchronized (DclConfig.class) {
          local = instance;
          if (local == null) {              // 2nd check, under the lock
            instance = local = new DclConfig();
          }
        }
      }
      return local;
    }
  }

  // 4. Holder idiom: lazy and lock-free. The JVM's class loading does the locking.
  static class HolderConfig {
    private HolderConfig() { System.out.println("  HolderConfig created"); }
    private static class Holder {
      static final HolderConfig INSTANCE = new HolderConfig();
    }
    static HolderConfig getInstance() { return Holder.INSTANCE; }
  }

  // 5. Enum: thread-safe, and safe from reflection and serialization.
  enum EnumConfig {
    INSTANCE;
    private int hits;
    int hit() { return ++hits; }
  }

  public static void main(String[] args) throws InterruptedException {
    System.out.println("eager  same? " + (EagerConfig.getInstance() == EagerConfig.getInstance()));
    System.out.println("sync   same? " + (SyncConfig.getInstance() == SyncConfig.getInstance()));

    ExecutorService pool = Executors.newFixedThreadPool(8);
    Set<DclConfig> seen = ConcurrentHashMap.newKeySet();
    for (int i = 0; i < 1000; i++) {
      pool.submit(() -> seen.add(DclConfig.getInstance()));
    }
    pool.shutdown();
    pool.awaitTermination(5, TimeUnit.SECONDS);
    System.out.println("dcl    distinct objects = " + seen.size() + ", constructor ran " + DclConfig.created + "x");

    System.out.println("before first HolderConfig.getInstance()");
    System.out.println("holder same? " + (HolderConfig.getInstance() == HolderConfig.getInstance()));
    EnumConfig.INSTANCE.hit();
    System.out.println("enum   hits = " + EnumConfig.INSTANCE.hit());
  }
}
