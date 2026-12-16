package com.lld.rate_limiter;

// what an API gateway maps to HTTP 429
public class RateLimitExceededException extends RuntimeException {
  private static final long serialVersionUID = 1L;
  private final String clientId;

  public RateLimitExceededException(String clientId) {
    super("Rate limit exceeded for client " + clientId);
    this.clientId = clientId;
  }

  public String getClientId() {
    return clientId;
  }
}
