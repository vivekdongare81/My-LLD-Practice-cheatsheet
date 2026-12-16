package com.lld.task_scheduler;

import static com.lld.task_scheduler.TaskScheduler.log;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.task_scheduler.retry.ExponentialBackoffRetryPolicy;
import com.lld.task_scheduler.retry.FixedRetryPolicy;
import com.lld.task_scheduler.retry.RetryPolicy;

public class App {
  public static void main(String[] args) throws InterruptedException {

    // ------- CREATE SCHEDULER WITH 2 WORKERS
    TaskScheduler scheduler = new TaskScheduler("pool", 2);

    // ------- ONE-TIME TASK WITH DELAY
    ScheduledTask report = scheduler.scheduleOnce("report", () -> log("report sent"), 300, Priority.MEDIUM,
        RetryPolicy.none());

    // ------- FAILING TASK: EXPONENTIAL BACKOFF 100, 200, 400ms THEN FAILED
    ScheduledTask sync = scheduler.scheduleOnce("sync", () -> {
      throw new IllegalStateException("db down");
    }, 0, Priority.HIGH, new ExponentialBackoffRetryPolicy(3, 100));

    // ------- FLAKY TASK: FIXED RETRY, WORKS ON THE 2ND ATTEMPT
    AtomicInteger calls = new AtomicInteger();
    ScheduledTask payout = scheduler.scheduleOnce("payout", () -> {
      if (calls.incrementAndGet() == 1) {
        throw new IllegalStateException("timeout");
      }
      log("payout done on attempt " + calls.get());
    }, 0, Priority.HIGH, new FixedRetryPolicy(2, 150));

    // ------- RECURRING TASKS
    ScheduledTask heartbeat = scheduler.scheduleAtFixedRate("heartbeat", () -> log("heartbeat"), 0, 100,
        Priority.LOW);
    ScheduledTask cleanup = scheduler.scheduleWithFixedDelay("cleanup", () -> {
      log("cleanup");
      pause(50);
    }, 50, 200, Priority.LOW);

    // ------- CANCEL HEARTBEAT AFTER 5 RUNS
    while (heartbeat.getRuns() < 5) {
      Thread.sleep(10);
    }
    scheduler.cancel(heartbeat.getId());
    Thread.sleep(600); // sync uses up its retries meanwhile

    // ------- PRIORITY: 1 WORKER BUSY, 3 TASKS BECOME DUE TOGETHER
    log("--- priority demo (1 worker) ---");
    TaskScheduler single = new TaskScheduler("solo", 1);
    single.scheduleOnce("blocker", () -> pause(150), 0, Priority.LOW, RetryPolicy.none());
    single.scheduleOnce("low-task", () -> log("low-task ran"), 50, Priority.LOW, RetryPolicy.none());
    single.scheduleOnce("high-task", () -> log("high-task ran"), 50, Priority.HIGH, RetryPolicy.none());
    single.scheduleOnce("medium-task", () -> log("medium-task ran"), 50, Priority.MEDIUM, RetryPolicy.none());
    Thread.sleep(400);
    single.shutdown(1000);

    // ------- GRACEFUL SHUTDOWN + STATUS REPORT
    scheduler.shutdown(1000);
    System.out.println("\nSTATUS REPORT");
    for (ScheduledTask t : List.of(report, sync, payout, heartbeat, cleanup)) {
      System.out.printf("%-4s %-10s %-10s runs=%d%n", t.getId(), t.getName(), t.getStatus(), t.getRuns());
    }
  }

  private static void pause(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
