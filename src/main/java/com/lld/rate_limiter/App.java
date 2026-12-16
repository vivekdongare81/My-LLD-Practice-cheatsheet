package com.lld.rate_limiter;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.rate_limiter.clock.ManualTimeSource;
import com.lld.rate_limiter.config.AlgorithmType;
import com.lld.rate_limiter.config.RateLimitConfig;

public class App {
  public static void main(String[] args) throws InterruptedException {

    // ------- BURST OF 10 WITH LIMIT 5 PER SECOND, THEN MOVE CLOCK +1.5s
    System.out.println("== Burst: 10 requests at once, limit 5/s ==");
    for (AlgorithmType type : AlgorithmType.values()) {
      ManualTimeSource clock = new ManualTimeSource(0);
      RateLimiterService service = new RateLimiterService(configFor(type, 5), clock);
      int first = burst(service, "user-1", 10);
      clock.advance(1500);
      int second = burst(service, "user-1", 10);
      System.out.printf("%-24s burst allowed=%d/10, after +1.5s allowed=%d/10%n", type, first, second);
    }
    System.out.println("(sliding counter allows 3 after +1.5s: half of the previous window still counts)");

    // ------- PER CLIENT KEYS AND TIERS
    System.out.println("\n== Per client keys: default 3/s, premium 10/s ==");
    ManualTimeSource clock = new ManualTimeSource(0);
    RateLimiterService api = new RateLimiterService(RateLimitConfig.fixedWindow(3, 1000), clock);
    api.setClientConfig("premium-1", RateLimitConfig.fixedWindow(10, 1000));
    System.out.println("user-a allowed " + burst(api, "user-a", 5) + "/5");
    System.out.println("user-b allowed " + burst(api, "user-b", 5) + "/5 (own bucket, not affected by user-a)");
    System.out.println("premium-1 allowed " + burst(api, "premium-1", 12) + "/12");
    System.out.println("tracked clients = " + api.trackedClients());
    try {
      api.enforce("user-a");
    } catch (RateLimitExceededException e) {
      System.out.println("enforce -> " + e.getMessage());
    }
    try {
      api.allowRequest(" ");
    } catch (IllegalArgumentException e) {
      System.out.println("blank client -> " + e.getMessage());
    }

    // ------- WINDOW BOUNDARY BURST (fixed window weakness)
    System.out.println("\n== Boundary: 5 requests at t=999ms and 5 at t=1000ms, limit 5/s ==");
    for (AlgorithmType type : new AlgorithmType[] { AlgorithmType.FIXED_WINDOW, AlgorithmType.SLIDING_WINDOW_LOG }) {
      ManualTimeSource c = new ManualTimeSource(999);
      RateLimiterService service = new RateLimiterService(configFor(type, 5), c);
      int allowed = burst(service, "user-1", 5);
      c.advance(1);
      allowed += burst(service, "user-1", 5);
      System.out.printf("%-24s allowed %d requests within 2ms%n", type, allowed);
    }

    // ------- CONCURRENCY: 10 threads x 20 requests on ONE key, limit 50
    System.out.println("\n== Concurrency: 10 threads x 20 requests, one key, limit 50 ==");
    for (AlgorithmType type : AlgorithmType.values()) {
      RateLimiterService service = new RateLimiterService(configFor(type, 50), new ManualTimeSource(0));
      int allowed = race(service, "hot-key", 10, 20);
      System.out.printf("%-24s allowed=%d, exactly the limit: %b%n", type, allowed, allowed == 50);
    }
  }

  // same limit for every algorithm; token bucket refills the full limit each second
  private static RateLimitConfig configFor(AlgorithmType type, int limit) {
    return switch (type) {
      case TOKEN_BUCKET -> RateLimitConfig.tokenBucket(limit, limit);
      case FIXED_WINDOW -> RateLimitConfig.fixedWindow(limit, 1000);
      case SLIDING_WINDOW_LOG -> RateLimitConfig.slidingWindowLog(limit, 1000);
      case SLIDING_WINDOW_COUNTER -> RateLimitConfig.slidingWindowCounter(limit, 1000);
    };
  }

  private static int burst(RateLimiterService service, String clientId, int requests) {
    int allowed = 0;
    for (int i = 0; i < requests; i++) {
      if (service.allowRequest(clientId)) {
        allowed++;
      }
    }
    return allowed;
  }

  private static int race(RateLimiterService service, String clientId, int threads, int perThread)
      throws InterruptedException {
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    CountDownLatch start = new CountDownLatch(1);
    CountDownLatch done = new CountDownLatch(threads);
    AtomicInteger allowed = new AtomicInteger();
    for (int t = 0; t < threads; t++) {
      pool.submit(() -> {
        try {
          start.await(); // all threads fire together
          for (int i = 0; i < perThread; i++) {
            if (service.allowRequest(clientId)) {
              allowed.incrementAndGet();
            }
          }
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        } finally {
          done.countDown();
        }
      });
    }
    start.countDown();
    done.await();
    pool.shutdown();
    pool.awaitTermination(2, TimeUnit.SECONDS);
    return allowed.get();
  }
}
