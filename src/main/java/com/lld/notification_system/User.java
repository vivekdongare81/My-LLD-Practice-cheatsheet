package com.lld.notification_system;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.lld.notification_system.channel.ChannelType;

public class User {
  private final String id;
  private final String name;
  private final Map<ChannelType, String> addresses = new ConcurrentHashMap<>(); // email / phone / device token
  private final Set<ChannelType> optedIn = ConcurrentHashMap.newKeySet();

  public User(String id, String name) {
    this.id = id;
    this.name = name;
  }

  public void optIn(ChannelType type, String address) {
    addresses.put(type, address);
    optedIn.add(type);
  }

  public void optOut(ChannelType type) {
    optedIn.remove(type);
  }

  public Set<ChannelType> getOptedInChannels() {
    return Set.copyOf(optedIn);
  }

  public Optional<String> addressFor(ChannelType type) {
    return Optional.ofNullable(addresses.get(type));
  }

  public String getId() {
    return id;
  }

  public String getName() {
    return name;
  }
}
