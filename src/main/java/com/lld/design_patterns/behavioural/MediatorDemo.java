package com.lld.design_patterns.behavioural;

// Mediator: inventory, payment and shipping never call each other. They tell the
// mediator what happened, and only the mediator knows what comes next.
public class MediatorDemo {

  enum Event { STOCK_RESERVED, PAID, PAYMENT_FAILED }

  interface Mediator {
    void notify(Event event, String orderId);
  }

  // colleagues: each one knows only the mediator
  static class Inventory {
    private final Mediator mediator;

    Inventory(Mediator mediator) {
      this.mediator = mediator;
    }

    void reserve(String id) {
      System.out.println("  inventory: reserved stock for " + id);
      mediator.notify(Event.STOCK_RESERVED, id);
    }

    void release(String id) {
      System.out.println("  inventory: released stock for " + id);
    }
  }

  static class Payment {
    private final Mediator mediator;

    Payment(Mediator mediator) {
      this.mediator = mediator;
    }

    void charge(String id) {
      boolean ok = !id.equals("ORD-2"); // pretend ORD-2's card is declined
      System.out.println("  payment: " + (ok ? "charged " : "declined ") + id);
      mediator.notify(ok ? Event.PAID : Event.PAYMENT_FAILED, id);
    }
  }

  static class Shipping {
    void ship(String id) {
      System.out.println("  shipping: shipped " + id);
    }
  }

  // the one place that knows the whole flow
  static final class OrderMediator implements Mediator {
    private final Inventory inventory = new Inventory(this);
    private final Payment payment = new Payment(this);
    private final Shipping shipping = new Shipping();

    void placeOrder(String id) {
      System.out.println("order " + id + ":");
      inventory.reserve(id);
    }

    @Override
    public void notify(Event event, String id) {
      switch (event) {
        case STOCK_RESERVED -> payment.charge(id);
        case PAID -> shipping.ship(id);
        case PAYMENT_FAILED -> inventory.release(id); // undo the earlier step
      }
    }
  }

  public static void main(String[] args) {
    OrderMediator mediator = new OrderMediator();
    mediator.placeOrder("ORD-1");
    mediator.placeOrder("ORD-2");
  }
}
