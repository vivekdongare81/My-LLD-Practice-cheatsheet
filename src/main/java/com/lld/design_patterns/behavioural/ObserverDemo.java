package com.lld.design_patterns.behavioural;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Observer: the order (subject) tells every listener when its status changes.
public class ObserverDemo {

  interface OrderListener {
    void onStatusChange(String orderId, String status);
  }

  static class Order {
    private final String id;
    // copy-on-write: safe when a listener subscribes or leaves while we loop
    private final List<OrderListener> listeners = new CopyOnWriteArrayList<>();

    Order(String id) {
      this.id = id;
    }

    void subscribe(OrderListener listener) {
      listeners.add(listener);
    }

    void unsubscribe(OrderListener listener) {
      listeners.remove(listener);
    }

    void setStatus(String status) {
      System.out.println("[order] " + id + " -> " + status);
      for (OrderListener listener : listeners) {
        try {
          listener.onStatusChange(id, status);
        } catch (RuntimeException e) { // one bad listener must not stop the rest
          System.out.println("  listener failed: " + e.getMessage());
        }
      }
    }
  }

  static class EmailListener implements OrderListener {
    @Override
    public void onStatusChange(String orderId, String status) {
      System.out.println("  email: your order " + orderId + " is " + status);
    }
  }

  public static void main(String[] args) {
    Order order = new Order("ORD-7");
    EmailListener email = new EmailListener();
    order.subscribe(email);
    order.subscribe((id, status) -> System.out.println("  sms: " + id + " " + status));
    order.subscribe((id, status) -> {
      if (status.equals("SHIPPED")) {
        throw new IllegalStateException("warehouse service down");
      }
      System.out.println("  warehouse: noted " + status);
    });

    order.setStatus("PAID");
    order.setStatus("SHIPPED");

    order.unsubscribe(email); // the user turned off email
    order.setStatus("DELIVERED");
  }
}
