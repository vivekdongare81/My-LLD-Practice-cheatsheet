package com.lld.food_delivery_system.assignment;

import java.util.List;

import com.lld.food_delivery_system.DeliveryAgent;
import com.lld.food_delivery_system.Order;

// orders free agents, best first; the service then claims one with CAS
public interface AssignmentStrategy {
  List<DeliveryAgent> rank(Order order, List<DeliveryAgent> freeAgents);
}
