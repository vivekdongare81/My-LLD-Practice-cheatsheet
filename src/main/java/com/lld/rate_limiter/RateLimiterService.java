package com.lld.rate_limiter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.lld.rate_limiter.algorithm.RateLimiter;
import com.lld.rate_limiter.algorithm.RateLimiterFactory;
import com.lld.rate_limiter.clock.TimeSource;
import com.lld.rate_limiter.config.RateLimitConfig;

// Entry point - one limiter per client key, created lazily from the client's config
public class RateLimiterService {
  private final RateLimitConfig defaultConfig;
  private final TimeSource clock;
  private final Map<String, RateLimitConfig> clientConfigs = new ConcurrentHashMap<>(); // tier overrides
  private final Map<String, RateLimiter> limiters = new ConcurrentHashMap<>();

  public RateLimiterService(RateLimitConfig defaultConfig, TimeSource clock) {
    if (defaultConfig == null || clock == null) {
      throw new IllegalArgumentException("config and clock are required");
    }
    this.defaultConfig = defaultConfig;
    this.clock = clock;
  }

  public boolean allowRequest(String clientId) {
    validate(clientId);
    return limiterFor(clientId).tryAcquire();
  }

  // same check, but throws - for callers that want to fail fast
  public void enforce(String clientId) {
    if (!allowRequest(clientId)) {
      throw new RateLimitExceededException(clientId);
    }
  }

  // e.g. a premium tier. The old limiter is dropped and rebuilt on the next request
  public void setClientConfig(String clientId, RateLimitConfig config) {
    validate(clientId);
    if (config == null) {
      throw new IllegalArgumentException("config is required");
    }
    clientConfigs.put(clientId, config);
    limiters.remove(clientId);
  }

  public int trackedClients() {
    return limiters.size();
  }

  // computeIfAbsent is atomic per key - two threads never build two limiters for one client
  private RateLimiter limiterFor(String clientId) {
    return limiters.computeIfAbsent(clientId,
        id -> RateLimiterFactory.create(clientConfigs.getOrDefault(id, defaultConfig), clock));
  }

  private void validate(String clientId) {
    if (clientId == null || clientId.isBlank()) {
      throw new IllegalArgumentException("clientId is required");
    }
  }
}
