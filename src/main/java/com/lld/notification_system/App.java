package com.lld.notification_system;

import java.util.List;

import com.lld.notification_system.channel.ChannelFactory;
import com.lld.notification_system.channel.ChannelType;
import com.lld.notification_system.channel.SmsChannel;
import com.lld.notification_system.event.EventBus;
import com.lld.notification_system.event.EventType;

public class App {
  public static void main(String[] args) throws InterruptedException {

    // ------- CREATE CHANNELS (SMS gateway is down for this demo)
    NotificationService notificationService = new NotificationService(List.of(
        ChannelFactory.create(ChannelType.EMAIL),
        ChannelFactory.create(ChannelType.PUSH),
        new SmsChannel(false)), 3, 100);

    // ------- TEMPLATES
    notificationService.addTemplate(EventType.ORDER_SHIPPED,
        new NotificationTemplate("Hi {name}, your order {orderId} has shipped"));
    notificationService.addTemplate(EventType.PAYMENT_FAILED,
        new NotificationTemplate("Hi {name}, payment for order {orderId} failed. Please retry"));

    // ------- USERS AND PREFERENCES
    User alice = new User("U1", "Alice");
    alice.optIn(ChannelType.EMAIL, "alice@example.com");
    alice.optIn(ChannelType.PUSH, "device-a1");
    alice.optIn(ChannelType.SMS, "+10000000001");
    alice.optOut(ChannelType.SMS); // keeps the number, stops SMS
    User bob = new User("U2", "Bob");
    bob.optIn(ChannelType.SMS, "+10000000002");
    bob.optIn(ChannelType.EMAIL, "bob@example.com");
    notificationService.registerUser(alice);
    notificationService.registerUser(bob);

    // ------- WIRE THE EVENT BUS (OBSERVER)
    EventBus eventBus = new EventBus();
    eventBus.subscribe(EventType.ORDER_SHIPPED, notificationService);
    eventBus.subscribe(EventType.PAYMENT_FAILED, notificationService);
    OrderService orderService = new OrderService(eventBus);

    // ------- PUBLISH EVENTS
    System.out.println("ORDER_SHIPPED for Alice -> email + push (SMS opted out)");
    orderService.shipOrder("ORD-1", "U1");
    Thread.sleep(100);
    System.out.println("PAYMENT_FAILED for Bob (HIGH) -> email + SMS, SMS gateway down");
    orderService.paymentFailed("ORD-2", "U2");

    // ------- GRACEFUL SHUTDOWN + STATUS REPORT
    notificationService.shutdown();
    System.out.println("\nDELIVERY STATUS");
    for (Notification n : notificationService.getNotifications()) {
      System.out.printf("%-3s user=%s %-5s %-6s %-6s attempts=%d%n", n.getId(), n.getUserId(), n.getChannel(),
          n.getPriority(), n.getStatus(), n.getAttempts());
    }
  }
}
