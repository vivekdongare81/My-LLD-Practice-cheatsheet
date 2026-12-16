package com.lld.task_scheduler.retry;

public class FixedRetryPolicy implements RetryPolicy {
  private final int maxRetries;
  private final long delayMillis;

  public FixedRetryPolicy(int maxRetries, long delayMillis) {
    this.maxRetries = maxRetries;
    this.delayMillis = delayMillis;
  }

  @Override
  public boolean shouldRetry(int failures) {
    return failures <= maxRetries;
  }

  @Override
  public long delayMillis(int failures) {
    return delayMillis;
  }
}
