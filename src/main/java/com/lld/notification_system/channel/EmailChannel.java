package com.lld.notification_system.channel;

public class EmailChannel implements NotificationChannel {

  @Override
  public ChannelType getType() {
    return ChannelType.EMAIL;
  }

  @Override
  public void send(String address, String message) {
    System.out.println("  [EMAIL] to " + address + ": " + message);
  }
}
