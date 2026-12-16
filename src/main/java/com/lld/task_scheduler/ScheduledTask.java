package com.lld.task_scheduler;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import com.lld.task_scheduler.retry.RetryPolicy;

// Delayed - so the DelayQueue only releases it when nextRunAt is reached
public class ScheduledTask implements Delayed {
  private final String id;
  private final String name;
  private final Runnable action;
  private final TaskType type;
  private final long periodMillis;
  private final Priority priority;
  private final RetryPolicy retryPolicy;
  private final AtomicReference<TaskStatus> status = new AtomicReference<>(TaskStatus.SCHEDULED);
  private volatile long nextRunAt;
  private volatile int runs;
  private int failures; // only touched by the worker running it

  ScheduledTask(String id, String name, Runnable action, TaskType type, long delayMillis, long periodMillis,
      Priority priority, RetryPolicy retryPolicy) {
    this.id = id;
    this.name = name;
    this.action = action;
    this.type = type;
    this.periodMillis = periodMillis;
    this.priority = priority;
    this.retryPolicy = retryPolicy;
    this.nextRunAt = System.currentTimeMillis() + delayMillis;
  }

  // CAS - a cancel and a worker start can race; exactly one of them wins
  boolean markRunning() {
    return status.compareAndSet(TaskStatus.SCHEDULED, TaskStatus.RUNNING);
  }

  boolean finish(TaskStatus next) {
    return status.compareAndSet(TaskStatus.RUNNING, next);
  }

  boolean cancel() {
    TaskStatus current = status.get();
    while (current == TaskStatus.SCHEDULED || current == TaskStatus.RUNNING) {
      if (status.compareAndSet(current, TaskStatus.CANCELLED)) {
        return true;
      }
      current = status.get();
    }
    return false; // already COMPLETED / FAILED / CANCELLED
  }

  void recordSuccess() {
    runs++;
    failures = 0;
  }

  int recordFailure() {
    return ++failures;
  }

  long nextRunAfterSuccess(long now) {
    return type == TaskType.FIXED_RATE ? nextRunAt + periodMillis : now + periodMillis;
  }

  boolean isRecurring() {
    return type != TaskType.ONE_TIME;
  }

  @Override
  public long getDelay(TimeUnit unit) {
    return unit.convert(nextRunAt - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  public int compareTo(Delayed other) {
    return Long.compare(nextRunAt, ((ScheduledTask) other).nextRunAt);
  }

  // ------------------

  void setNextRunAt(long nextRunAt) {
    this.nextRunAt = nextRunAt;
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  Runnable getAction() {
    return action;
  }

  public Priority getPriority() {
    return priority;
  }

  RetryPolicy getRetryPolicy() {
    return retryPolicy;
  }

  public TaskStatus getStatus() {
    return status.get();
  }

  public int getRuns() {
    return runs;
  }

  public long getNextRunAt() {
    return nextRunAt;
  }
}
