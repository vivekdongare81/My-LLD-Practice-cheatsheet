package com.lld.notification_system.channel;

// FACTORY - callers ask for a channel type, not a concrete class
public final class ChannelFactory {

  private ChannelFactory() {
  }

  public static NotificationChannel create(ChannelType type) {
    return switch (type) {
      case EMAIL -> new EmailChannel();
      case SMS -> new SmsChannel(true);
      case PUSH -> new PushChannel();
    };
  }
}
