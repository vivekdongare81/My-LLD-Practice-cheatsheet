package com.lld.task_scheduler.retry;

// delay doubles each time: base, 2*base, 4*base ...
public class ExponentialBackoffRetryPolicy implements RetryPolicy {
  private final int maxRetries;
  private final long baseDelayMillis;

  public ExponentialBackoffRetryPolicy(int maxRetries, long baseDelayMillis) {
    this.maxRetries = maxRetries;
    this.baseDelayMillis = baseDelayMillis;
  }

  @Override
  public boolean shouldRetry(int failures) {
    return failures <= maxRetries;
  }

  @Override
  public long delayMillis(int failures) {
    return baseDelayMillis << (failures - 1);
  }
}
