package com.lld.food_delivery_system;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.lld.food_delivery_system.payment.UpiPayment;

public class App {
  public static void main(String[] args) throws InterruptedException {
    FoodDeliveryService service = FoodDeliveryService.getInstance();
    // one observer standing in for customer / restaurant / agent notifications
    service.addObserver(order -> System.out.println("  [notify " + order.getCustomer().getName()
        + ", " + order.getRestaurant().getName()
        + (order.getAgent() == null ? "" : ", agent " + order.getAgent().getName())
        + "] " + order.getId() + " " + order.getStatus()));

    // ------- REGISTER RESTAURANT, MENU, CUSTOMERS, AGENTS
    Restaurant restaurant = new Restaurant("R1", "Spice Hub", new Location(0, 0));
    restaurant.addItem(new Item("I1", "Veg Biryani", 180));
    restaurant.addItem(new Item("I2", "Paneer Roll", 120));
    service.registerRestaurant(restaurant);
    service.registerCustomer(new Customer("C1", "Asha"));
    service.registerCustomer(new Customer("C2", "Ravi"));
    service.registerAgent(new DeliveryAgent("A1", "Mani", new Location(1, 1)));
    service.registerAgent(new DeliveryAgent("A2", "Suresh", new Location(3, 4)));

    // ------- PLACE ORDER -> CONFIRM -> PREPARING -> OUT_FOR_DELIVERY -> DELIVERED
    Order order = service.placeOrder("C1", "R1", Map.of("I1", 2, "I2", 1), new UpiPayment("asha@upi"));
    advance(service, order, OrderStatus.CONFIRMED, OrderStatus.PREPARING,
        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);

    // ------- CANCEL: allowed before PREPARING, rejected after
    Order early = service.placeOrder("C2", "R1", Map.of("I2", 1), new UpiPayment("ravi@upi"));
    service.cancelOrder(early.getId());
    Order late = service.placeOrder("C2", "R1", Map.of("I1", 1), new UpiPayment("ravi@upi"));
    advance(service, late, OrderStatus.CONFIRMED, OrderStatus.PREPARING);
    try {
      service.cancelOrder(late.getId());
    } catch (IllegalStateException e) {
      System.out.println("Rejected: " + e.getMessage());
    }
    advance(service, late, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);

    // ------- CONCURRENCY: 3 orders confirmed at the same time, only 2 agents
    System.out.println("\n--- 3 orders confirmed together, 2 agents");
    List<Order> rush = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      rush.add(service.placeOrder("C1", "R1", Map.of("I2", 1), new UpiPayment("asha@upi")));
    }
    List<Thread> threads = new ArrayList<>();
    for (Order o : rush) {
      threads.add(new Thread(() -> service.updateOrderStatus(o.getId(), OrderStatus.CONFIRMED)));
    }
    threads.forEach(Thread::start);
    for (Thread t : threads) {
      t.join();
    }
    printAgents(service);

    Order delivered = rush.stream().filter(o -> o.getAgent() != null).findFirst().orElseThrow();
    advance(service, delivered, OrderStatus.PREPARING, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED);
    System.out.println("After " + delivered.getId() + " is delivered, the waiting order gets the free agent:");
    printAgents(service);
  }

  private static void advance(FoodDeliveryService service, Order order, OrderStatus... steps) {
    for (OrderStatus step : steps) {
      service.updateOrderStatus(order.getId(), step);
    }
  }

  private static void printAgents(FoodDeliveryService service) {
    for (DeliveryAgent agent : service.getAgents()) {
      System.out.println("  agent " + agent.getName() + " holds " + agent.getCurrentOrderId());
    }
  }
}
