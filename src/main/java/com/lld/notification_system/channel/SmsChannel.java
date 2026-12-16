package com.lld.notification_system.channel;

public class SmsChannel implements NotificationChannel {
  private final boolean gatewayUp; // false = simulate an SMS gateway outage

  public SmsChannel(boolean gatewayUp) {
    this.gatewayUp = gatewayUp;
  }

  @Override
  public ChannelType getType() {
    return ChannelType.SMS;
  }

  @Override
  public void send(String address, String message) throws ChannelUnavailableException {
    if (!gatewayUp) {
      throw new ChannelUnavailableException("SMS gateway timeout");
    }
    System.out.println("  [SMS] to " + address + ": " + message);
  }
}
