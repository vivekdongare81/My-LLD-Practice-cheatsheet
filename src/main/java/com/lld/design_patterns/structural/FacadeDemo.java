package com.lld.design_patterns.structural;

// FACADE - one simple entry point in front of a complex subsystem
public class FacadeDemo {

  // ---- The subsystem: four services, each with its own API
  static class InventoryService {
    boolean reserve(String sku, int qty) {
      System.out.println("  inventory: reserved " + qty + " x " + sku);
      return true;
    }

    void release(String sku, int qty) { System.out.println("  inventory: released " + qty + " x " + sku); }
  }

  static class PaymentService {
    boolean charge(String orderId, double amount) {
      boolean ok = amount <= 10_000;
      System.out.println("  payment: charge " + amount + " for " + orderId + (ok ? " OK" : " DECLINED"));
      return ok;
    }
  }

  static class ShippingService {
    String schedule(String orderId, String address) {
      System.out.println("  shipping: pickup booked to " + address);
      return "TRK-" + orderId;
    }
  }

  static class NotificationService {
    void send(String msg) { System.out.println("  notify: " + msg); }
  }

  // ---- The facade: knows the order of calls and the undo steps; callers don't
  static class OrderFacade {
    private final InventoryService inventory = new InventoryService();
    private final PaymentService payment = new PaymentService();
    private final ShippingService shipping = new ShippingService();
    private final NotificationService notifier = new NotificationService();

    String placeOrder(String orderId, String sku, int qty, double amount, String address) {
      if (!inventory.reserve(sku, qty)) {
        return "FAILED: out of stock";
      }
      if (!payment.charge(orderId, amount)) {
        inventory.release(sku, qty);                  // compensate the earlier step
        notifier.send("order " + orderId + " failed: payment declined");
        return "FAILED: payment";
      }
      String tracking = shipping.schedule(orderId, address);
      notifier.send("order " + orderId + " confirmed, tracking " + tracking);
      return "OK " + tracking;
    }
  }

  public static void main(String[] args) {
    OrderFacade shop = new OrderFacade();
    System.out.println("result: " + shop.placeOrder("O-1", "MUG", 2, 499, "Pune"));
    System.out.println("result: " + shop.placeOrder("O-2", "TV", 1, 45_000, "Delhi"));
  }
}
