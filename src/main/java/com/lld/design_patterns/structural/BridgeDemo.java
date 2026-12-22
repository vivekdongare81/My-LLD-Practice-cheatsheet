package com.lld.design_patterns.structural;

// BRIDGE - split two dimensions that vary independently into two hierarchies
//
// Without it: AlertEmail, AlertSms, PromoEmail, PromoSms ... (types x channels classes).
// With it:    2 message types + 2 channels = 4 classes, and they combine freely.
public class BridgeDemo {

  // ---- Implementor hierarchy: HOW a message is delivered
  interface Channel {
    void deliver(String to, String text);
  }

  static class EmailChannel implements Channel {
    public void deliver(String to, String text) { System.out.println("  [email -> " + to + "] " + text); }
  }

  static class SmsChannel implements Channel {
    public void deliver(String to, String text) {
      String shortText = text.length() > 30 ? text.substring(0, 30) + "..." : text;
      System.out.println("  [sms -> " + to + "] " + shortText);
    }
  }

  // ---- Abstraction hierarchy: WHAT is sent. It holds a Channel: that link is the bridge.
  abstract static class Message {
    protected final Channel channel;

    Message(Channel channel) { this.channel = channel; }

    abstract void send(String to);
  }

  static class AlertMessage extends Message {
    private final String event;

    AlertMessage(Channel channel, String event) {
      super(channel);
      this.event = event;
    }

    void send(String to) { channel.deliver(to, "ALERT: " + event.toUpperCase() + " - act now"); }
  }

  static class PromoMessage extends Message {
    private final String offer;

    PromoMessage(Channel channel, String offer) {
      super(channel);
      this.offer = offer;
    }

    void send(String to) { channel.deliver(to, "Hi! " + offer + ". Reply STOP to opt out."); }
  }

  public static void main(String[] args) {
    Channel email = new EmailChannel();
    Channel sms = new SmsChannel();
    new AlertMessage(email, "login from new device").send("asha@example.com");
    new AlertMessage(sms, "login from new device").send("user-77");
    new PromoMessage(email, "20% off on mugs").send("asha@example.com");
    new PromoMessage(sms, "20% off on mugs").send("user-77");
  }
}
