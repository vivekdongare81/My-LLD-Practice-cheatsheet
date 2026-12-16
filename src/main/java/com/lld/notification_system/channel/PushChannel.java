package com.lld.notification_system.channel;

public class PushChannel implements NotificationChannel {

  @Override
  public ChannelType getType() {
    return ChannelType.PUSH;
  }

  @Override
  public void send(String address, String message) {
    System.out.println("  [PUSH] to device " + address + ": " + message);
  }
}
