package com.lld.notification_system;

import com.lld.notification_system.channel.ChannelType;

// one message to one user on one channel - the unit of delivery tracking
public class Notification {
  private final String id;
  private final String userId;
  private final ChannelType channel;
  private final String message;
  private final Priority priority;
  private volatile DeliveryStatus status = DeliveryStatus.PENDING; // written by worker, read by report
  private volatile int attempts;

  public Notification(String id, String userId, ChannelType channel, String message, Priority priority) {
    this.id = id;
    this.userId = userId;
    this.channel = channel;
    this.message = message;
    this.priority = priority;
  }

  void recordAttempt() {
    attempts++; // only the one worker delivering it writes this
  }

  void setStatus(DeliveryStatus status) {
    this.status = status;
  }

  // ------------------

  public String getId() {
    return id;
  }

  public String getUserId() {
    return userId;
  }

  public ChannelType getChannel() {
    return channel;
  }

  public String getMessage() {
    return message;
  }

  public Priority getPriority() {
    return priority;
  }

  public DeliveryStatus getStatus() {
    return status;
  }

  public int getAttempts() {
    return attempts;
  }
}
