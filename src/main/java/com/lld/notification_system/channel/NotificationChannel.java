package com.lld.notification_system.channel;

// STRATEGY - each channel knows how to deliver to its own address type
public interface NotificationChannel {
  ChannelType getType();

  void send(String address, String message) throws ChannelUnavailableException;
}
