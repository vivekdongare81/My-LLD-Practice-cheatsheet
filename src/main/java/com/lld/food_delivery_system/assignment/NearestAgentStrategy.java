package com.lld.food_delivery_system.assignment;

import java.util.Comparator;
import java.util.List;

import com.lld.food_delivery_system.DeliveryAgent;
import com.lld.food_delivery_system.Location;
import com.lld.food_delivery_system.Order;

public class NearestAgentStrategy implements AssignmentStrategy {

  @Override
  public List<DeliveryAgent> rank(Order order, List<DeliveryAgent> freeAgents) {
    Location restaurant = order.getRestaurant().getLocation();
    return freeAgents.stream()
        .sorted(Comparator.comparingDouble(a -> a.getLocation().distanceTo(restaurant)))
        .toList();
  }
}
