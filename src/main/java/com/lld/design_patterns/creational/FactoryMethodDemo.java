package com.lld.design_patterns.creational;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;

// SIMPLE FACTORY vs REGISTRY FACTORY vs FACTORY METHOD
public class FactoryMethodDemo {

  interface Notifier { void send(String to, String msg); }

  static class EmailNotifier implements Notifier {
    public void send(String to, String msg) { System.out.println("  EMAIL to " + to + ": " + msg); }
  }

  static class SmsNotifier implements Notifier {
    public void send(String to, String msg) { System.out.println("  SMS to " + to + ": " + msg); }
  }

  static class PushNotifier implements Notifier {
    public void send(String to, String msg) { System.out.println("  PUSH to " + to + ": " + msg); }
  }

  enum Channel { EMAIL, SMS, PUSH }

  // ---- 1. Simple factory (an idiom, not a GoF pattern): one static method picks the class
  static class NotifierFactory {
    static Notifier create(Channel channel) {
      return switch (channel) {
        case EMAIL -> new EmailNotifier();
        case SMS -> new SmsNotifier();
        case PUSH -> new PushNotifier();
      };
    }
  }

  // ---- 1b. Registry factory: a new channel is one register() call, no switch to edit
  static class NotifierRegistry {
    private final Map<Channel, Supplier<Notifier>> makers = new EnumMap<>(Channel.class);
    void register(Channel c, Supplier<Notifier> maker) { makers.put(c, maker); }
    Notifier create(Channel c) {
      Supplier<Notifier> maker = makers.get(c);
      if (maker == null) throw new IllegalArgumentException("no notifier for " + c);
      return maker.get();
    }
  }

  // ---- 2. Factory Method (GoF): the parent owns the workflow, a subclass picks the product
  abstract static class AlertService {
    protected abstract Notifier createNotifier();   // the factory method

    void alert(String to, String msg) {             // works with any Notifier
      Notifier n = createNotifier();
      System.out.println("  " + getClass().getSimpleName() + " uses " + n.getClass().getSimpleName());
      n.send(to, msg);
    }
  }

  static class OtpAlertService extends AlertService {
    protected Notifier createNotifier() { return new SmsNotifier(); }
  }

  static class ReceiptAlertService extends AlertService {
    protected Notifier createNotifier() { return new EmailNotifier(); }
  }

  public static void main(String[] args) {
    System.out.println("Simple factory:");
    NotifierFactory.create(Channel.PUSH).send("user-1", "order shipped");

    System.out.println("Registry factory:");
    NotifierRegistry registry = new NotifierRegistry();
    registry.register(Channel.SMS, SmsNotifier::new);
    registry.create(Channel.SMS).send("user-2", "OTP 4821");

    System.out.println("Factory method:");
    new OtpAlertService().alert("user-3", "OTP 9930");
    new ReceiptAlertService().alert("user-4", "receipt #77");
  }
}
