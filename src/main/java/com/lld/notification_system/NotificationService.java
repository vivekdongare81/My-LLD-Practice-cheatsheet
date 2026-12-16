package com.lld.notification_system;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.notification_system.channel.ChannelType;
import com.lld.notification_system.channel.ChannelUnavailableException;
import com.lld.notification_system.channel.NotificationChannel;
import com.lld.notification_system.event.Event;
import com.lld.notification_system.event.EventListener;
import com.lld.notification_system.event.EventType;

// Subscribes to business events, picks channels from user preferences, sends async with retry
public class NotificationService implements EventListener {
  private final Map<ChannelType, NotificationChannel> channels = new EnumMap<>(ChannelType.class);
  private final Map<String, User> users = new ConcurrentHashMap<>();
  private final Map<EventType, NotificationTemplate> templates = new ConcurrentHashMap<>();
  private final Map<Integer, Notification> notifications = new ConcurrentSkipListMap<>(); // delivery tracking, by id
  private final Map<Priority, ExecutorService> executors = new EnumMap<>(Priority.class);
  private final AtomicInteger ids = new AtomicInteger();
  private final int maxAttempts;
  private final long baseBackoffMillis;

  public NotificationService(List<NotificationChannel> channelList, int maxAttempts, long baseBackoffMillis) {
    channelList.forEach(c -> channels.put(c.getType(), c));
    this.maxAttempts = maxAttempts;
    this.baseBackoffMillis = baseBackoffMillis;
    // separate pools, so a bulk NORMAL send never delays a HIGH one
    executors.put(Priority.HIGH, Executors.newFixedThreadPool(2));
    executors.put(Priority.NORMAL, Executors.newFixedThreadPool(2));
  }

  public void registerUser(User user) {
    users.put(user.getId(), user);
  }

  public void addTemplate(EventType type, NotificationTemplate template) {
    templates.put(type, template);
  }

  @Override
  public void onEvent(Event event) {
    User user = users.get(event.getUserId());
    NotificationTemplate template = templates.get(event.getType());
    if (user == null || template == null) {
      throw new IllegalArgumentException("No user or template for " + event.getType());
    }
    Map<String, String> values = new HashMap<>(event.getData());
    values.put("name", user.getName());
    String message = template.render(values);

    for (ChannelType type : user.getOptedInChannels()) {
      NotificationChannel channel = channels.get(type);
      String address = user.addressFor(type).orElse(null);
      if (channel == null || address == null) {
        continue;
      }
      int id = ids.incrementAndGet();
      Notification n = new Notification("N" + id, user.getId(), type, message, event.getPriority());
      notifications.put(id, n);
      executors.get(n.getPriority()).execute(() -> deliver(n, channel, address));
    }
  }

  // retry with exponential backoff, then FAILED
  private void deliver(Notification n, NotificationChannel channel, String address) {
    long backoff = baseBackoffMillis;
    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      n.recordAttempt();
      try {
        channel.send(address, n.getMessage());
        n.setStatus(DeliveryStatus.SENT);
        return;
      } catch (ChannelUnavailableException e) {
        if (attempt < maxAttempts) {
          n.setStatus(DeliveryStatus.RETRYING);
          System.out.println("  " + n.getId() + " " + n.getChannel() + " attempt " + attempt + " failed ("
              + e.getMessage() + "), retry in " + backoff + "ms");
          sleep(backoff);
          backoff *= 2;
        }
      }
    }
    n.setStatus(DeliveryStatus.FAILED);
    System.out.println("  " + n.getId() + " " + n.getChannel() + " FAILED after " + maxAttempts + " attempts");
  }

  public List<Notification> getNotifications() {
    return List.copyOf(notifications.values());
  }

  // graceful - lets queued and in-flight sends finish
  public void shutdown() throws InterruptedException {
    for (ExecutorService executor : executors.values()) {
      executor.shutdown();
    }
    for (ExecutorService executor : executors.values()) {
      executor.awaitTermination(5, TimeUnit.SECONDS);
    }
  }

  private static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
