package com.lld.task_scheduler;

public enum TaskType {
  ONE_TIME,
  FIXED_RATE, // next run = previous planned time + period
  FIXED_DELAY // next run = end of previous run + period
}
