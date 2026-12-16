package com.lld.task_scheduler.retry;

// STRATEGY - how many times and how long to wait before retrying a failed run
public interface RetryPolicy {
  boolean shouldRetry(int failures);

  long delayMillis(int failures);

  static RetryPolicy none() {
    return new FixedRetryPolicy(0, 0);
  }
}
