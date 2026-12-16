package com.lld.task_scheduler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.task_scheduler.retry.RetryPolicy;

// Two queues: DelayQueue holds tasks until they are due (time order),
// the dispatcher moves due tasks to a ready queue ordered by priority, workers take from it.
public class TaskScheduler {
  private static final long START = System.currentTimeMillis();

  private final DelayQueue<ScheduledTask> waiting = new DelayQueue<>();
  private final PriorityBlockingQueue<ScheduledTask> ready = new PriorityBlockingQueue<>(16,
      Comparator.comparing(ScheduledTask::getPriority).thenComparingLong(ScheduledTask::getNextRunAt));
  private final Map<String, ScheduledTask> tasks = new ConcurrentHashMap<>();
  private final AtomicInteger idCounter = new AtomicInteger();
  private final List<Thread> workers = new ArrayList<>();
  private final String name;
  private final Thread dispatcher;
  private volatile boolean running = true;

  public TaskScheduler(String name, int workerCount) {
    if (workerCount <= 0) {
      throw new IllegalArgumentException("workerCount must be positive");
    }
    this.name = name;
    dispatcher = daemon(name + "-dispatcher", this::dispatchLoop);
    for (int i = 1; i <= workerCount; i++) {
      workers.add(daemon(name + "-w" + i, this::workerLoop));
    }
    dispatcher.start();
    workers.forEach(Thread::start);
  }

  public ScheduledTask scheduleOnce(String name, Runnable action, long delayMillis, Priority priority,
      RetryPolicy retryPolicy) {
    return submit(name, action, TaskType.ONE_TIME, delayMillis, 0, priority, retryPolicy);
  }

  public ScheduledTask scheduleAtFixedRate(String name, Runnable action, long initialDelayMillis,
      long periodMillis, Priority priority) {
    return submit(name, action, TaskType.FIXED_RATE, initialDelayMillis, periodMillis, priority, RetryPolicy.none());
  }

  public ScheduledTask scheduleWithFixedDelay(String name, Runnable action, long initialDelayMillis,
      long delayMillis, Priority priority) {
    return submit(name, action, TaskType.FIXED_DELAY, initialDelayMillis, delayMillis, priority, RetryPolicy.none());
  }

  public boolean cancel(String taskId) {
    ScheduledTask task = tasks.get(taskId);
    if (task == null || !task.cancel()) {
      return false;
    }
    waiting.remove(task); // if it is running, it just won't be rescheduled
    ready.remove(task);
    log(task.getName() + " CANCELLED after " + task.getRuns() + " runs");
    return true;
  }

  public TaskStatus getStatus(String taskId) {
    ScheduledTask task = tasks.get(taskId);
    if (task == null) {
      throw new IllegalArgumentException("Unknown task " + taskId);
    }
    return task.getStatus();
  }

  // graceful: no new tasks, not-yet-due tasks cancelled, ready/running tasks finish
  public void shutdown(long timeoutMillis) throws InterruptedException {
    running = false;
    dispatcher.interrupt();
    waiting.forEach(ScheduledTask::cancel);
    waiting.clear();
    for (Thread worker : workers) {
      worker.join(timeoutMillis);
    }
    log(name + " shut down");
  }

  private ScheduledTask submit(String name, Runnable action, TaskType type, long delayMillis, long periodMillis,
      Priority priority, RetryPolicy retryPolicy) {
    if (!running) {
      throw new IllegalStateException("Scheduler is shut down");
    }
    if (name == null || action == null || priority == null || retryPolicy == null || delayMillis < 0
        || (type != TaskType.ONE_TIME && periodMillis <= 0)) {
      throw new IllegalArgumentException("Invalid task " + name);
    }
    String id = "T" + idCounter.incrementAndGet();
    ScheduledTask task = new ScheduledTask(id, name, action, type, delayMillis, periodMillis, priority, retryPolicy);
    tasks.put(id, task);
    waiting.put(task);
    return task;
  }

  private void dispatchLoop() {
    try {
      while (running) {
        ScheduledTask due = waiting.take(); // blocks until the earliest task is due
        if (due.getStatus() == TaskStatus.SCHEDULED) {
          ready.put(due);
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void workerLoop() {
    try {
      while (running || !ready.isEmpty()) {
        ScheduledTask task = ready.poll(50, TimeUnit.MILLISECONDS);
        if (task != null) {
          execute(task);
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  private void execute(ScheduledTask task) {
    if (!task.markRunning()) {
      return; // cancelled while waiting
    }
    try {
      task.getAction().run();
      task.recordSuccess();
      if (task.isRecurring()) {
        reschedule(task, task.nextRunAfterSuccess(System.currentTimeMillis()));
      } else if (task.finish(TaskStatus.COMPLETED)) {
        log(task.getName() + " COMPLETED");
      }
    } catch (RuntimeException e) {
      int failures = task.recordFailure();
      if (task.getRetryPolicy().shouldRetry(failures)) {
        long delay = task.getRetryPolicy().delayMillis(failures);
        log(task.getName() + " failed (" + e.getMessage() + "), retry #" + failures + " in " + delay + "ms");
        reschedule(task, System.currentTimeMillis() + delay);
      } else if (task.finish(TaskStatus.FAILED)) {
        log(task.getName() + " FAILED after " + failures + " attempts");
      }
    }
  }

  private void reschedule(ScheduledTask task, long nextRunAt) {
    task.setNextRunAt(nextRunAt);
    // CAS fails if cancel() won while the task was running
    if (running && task.finish(TaskStatus.SCHEDULED)) {
      waiting.put(task);
    } else {
      task.cancel();
    }
  }

  private static Thread daemon(String name, Runnable body) {
    Thread t = new Thread(body, name);
    t.setDaemon(true);
    return t;
  }

  public static void log(String message) {
    System.out.printf("[%5dms] %-9s %s%n", System.currentTimeMillis() - START,
        Thread.currentThread().getName(), message);
  }
}
