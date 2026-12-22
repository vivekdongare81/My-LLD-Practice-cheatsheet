package com.lld.design_patterns.principles;

import java.util.ArrayList;
import java.util.List;

// DIP - high-level code depends on abstractions, not on concrete low-level classes
public class DependencyInversionDemo {

  // ---- VIOLATION: OrderService creates its own concrete helpers
  static class SqlOrderRepository {
    void save(String orderId) {
      System.out.println("[bad]  SQL insert " + orderId);
    }
  }

  static class BadOrderService {
    private final SqlOrderRepository repo = new SqlOrderRepository(); // hard-wired
    void place(String orderId) {
      repo.save(orderId); // cannot swap DB or test without a real DB
    }
  }

  // ---- FIX: the high-level module owns the interfaces it needs
  interface OrderRepository {
    void save(String orderId);
  }

  interface Notifier {
    void send(String msg);
  }

  static class OrderService {
    private final OrderRepository repo;
    private final Notifier notifier;

    OrderService(OrderRepository repo, Notifier notifier) { // constructor injection
      this.repo = repo;
      this.notifier = notifier;
    }

    void place(String orderId) {
      repo.save(orderId);
      notifier.send("order " + orderId + " placed");
    }
  }

  static class InMemoryOrderRepository implements OrderRepository {
    final List<String> saved = new ArrayList<>();

    public void save(String orderId) {
      saved.add(orderId);
    }
  }

  public static void main(String[] args) {
    new BadOrderService().place("O-1");

    InMemoryOrderRepository repo = new InMemoryOrderRepository();
    OrderService sms = new OrderService(repo, msg -> System.out.println("[good] SMS: " + msg));
    sms.place("O-2");
    OrderService email = new OrderService(repo, msg -> System.out.println("[good] EMAIL: " + msg));
    email.place("O-3");
    System.out.println("[good] saved in memory: " + repo.saved);
  }
}
