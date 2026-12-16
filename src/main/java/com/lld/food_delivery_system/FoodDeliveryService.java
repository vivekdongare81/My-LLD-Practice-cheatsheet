package com.lld.food_delivery_system;

import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.food_delivery_system.assignment.AssignmentStrategy;
import com.lld.food_delivery_system.assignment.NearestAgentStrategy;
import com.lld.food_delivery_system.payment.PaymentStrategy;

public class FoodDeliveryService {
  private final Map<String, Customer> customers = new ConcurrentHashMap<>();
  private final Map<String, Restaurant> restaurants = new ConcurrentHashMap<>();
  private final Map<String, DeliveryAgent> agents = new ConcurrentHashMap<>();
  private final Map<String, Order> orders = new ConcurrentHashMap<>();
  private final Queue<Order> waitingForAgent = new ConcurrentLinkedQueue<>();
  private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();
  private final AtomicInteger orderCounter = new AtomicInteger();
  private volatile AssignmentStrategy assignmentStrategy = new NearestAgentStrategy();

  private FoodDeliveryService() {
  }

  // Holder SINGLETON: lazy, thread safe, no locking (JVM class init does it)
  private static class Holder {
    private static final FoodDeliveryService INSTANCE = new FoodDeliveryService();
  }

  public static FoodDeliveryService getInstance() {
    return Holder.INSTANCE;
  }

  public void registerCustomer(Customer customer) {
    customers.put(customer.getId(), customer);
  }

  public void registerRestaurant(Restaurant restaurant) {
    restaurants.put(restaurant.getId(), restaurant);
  }

  public void registerAgent(DeliveryAgent agent) {
    agents.put(agent.getId(), agent);
  }

  public Order placeOrder(String customerId, String restaurantId, Map<String, Integer> itemQuantities,
      PaymentStrategy payment) {
    Customer customer = find(customers, customerId, "customer");
    Restaurant restaurant = find(restaurants, restaurantId, "restaurant");
    if (itemQuantities.isEmpty()) {
      throw new IllegalArgumentException("Order needs at least one item");
    }
    List<OrderItem> items = itemQuantities.entrySet().stream()
        .map(e -> new OrderItem(restaurant.getItem(e.getKey()), e.getValue()))
        .toList();
    Order order = new Order("ORD-" + orderCounter.incrementAndGet(), customer, restaurant, items);
    if (!payment.pay(order.getId(), order.getTotal())) {
      throw new IllegalStateException("Payment failed for " + order.getId());
    }
    orders.put(order.getId(), order);
    notifyObservers(order);
    return order;
  }

  public void updateOrderStatus(String orderId, OrderStatus next) {
    if (next == OrderStatus.CANCELLED) {
      cancelOrder(orderId);
      return;
    }
    Order order = find(orders, orderId, "order");
    if (next == OrderStatus.OUT_FOR_DELIVERY && order.getAgent() == null) {
      throw new IllegalStateException("No agent assigned yet for " + orderId);
    }
    order.moveTo(next); // the transition table rejects illegal moves
    notifyObservers(order);
    if (next == OrderStatus.CONFIRMED) {
      assignAgent(order); // agent starts riding to the restaurant while food is cooked
    } else if (next == OrderStatus.DELIVERED) {
      releaseAgent(order);
    }
  }

  public void cancelOrder(String orderId) {
    Order order = find(orders, orderId, "order");
    order.moveTo(OrderStatus.CANCELLED); // only from PENDING / CONFIRMED
    notifyObservers(order);
    releaseAgent(order);
  }

  private void assignAgent(Order order) {
    List<DeliveryAgent> free = agents.values().stream().filter(DeliveryAgent::isAvailable).toList();
    for (DeliveryAgent agent : assignmentStrategy.rank(order, free)) {
      if (agent.tryAssign(order.getId())) { // lost the race? try the next agent
        order.setAgent(agent);
        System.out.println("  agent " + agent.getName() + " assigned to " + order.getId());
        return;
      }
    }
    waitingForAgent.add(order);
    System.out.println("  " + order.getId() + " waiting for a free agent");
  }

  // a freed agent picks up the oldest waiting order
  private void releaseAgent(Order order) {
    DeliveryAgent agent = order.getAgent();
    if (agent == null) {
      waitingForAgent.remove(order);
      return;
    }
    agent.release(order.getId());
    Order next;
    while ((next = waitingForAgent.poll()) != null) {
      OrderStatus status = next.getStatus();
      if (status == OrderStatus.CONFIRMED || status == OrderStatus.PREPARING) {
        assignAgent(next);
        return;
      }
    }
  }

  public void addObserver(OrderObserver observer) {
    observers.add(observer);
  }

  private void notifyObservers(Order order) {
    observers.forEach(o -> o.onOrderUpdate(order));
  }

  public List<DeliveryAgent> getAgents() {
    return List.copyOf(agents.values());
  }

  private static <T> T find(Map<String, T> map, String id, String what) {
    T value = map.get(id);
    if (value == null) {
      throw new IllegalArgumentException("Unknown " + what + " " + id);
    }
    return value;
  }

  public void setAssignmentStrategy(AssignmentStrategy assignmentStrategy) {
    this.assignmentStrategy = assignmentStrategy;
  }
}
