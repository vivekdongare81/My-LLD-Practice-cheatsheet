package com.lld.notification_system.channel;

public class ChannelUnavailableException extends Exception {
  private static final long serialVersionUID = 1L;

  public ChannelUnavailableException(String message) {
    super(message);
  }
}
