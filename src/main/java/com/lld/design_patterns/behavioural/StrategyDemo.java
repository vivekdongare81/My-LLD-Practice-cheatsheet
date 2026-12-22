package com.lld.design_patterns.behavioural;

import java.util.Map;

// Strategy: checkout picks HOW to pay at runtime; each way of paying is its own class.
public class StrategyDemo {

  interface PaymentStrategy {
    String pay(double amount);
  }

  static class CardPayment implements PaymentStrategy {
    private final String last4;

    CardPayment(String last4) {
      this.last4 = last4;
    }

    @Override
    public String pay(double amount) {
      double fee = amount * 0.02; // card network fee
      return "paid " + (amount + fee) + " by card ****" + last4;
    }
  }

  static class UpiPayment implements PaymentStrategy {
    private final String upiId;

    UpiPayment(String upiId) {
      this.upiId = upiId;
    }

    @Override
    public String pay(double amount) {
      return "paid " + amount + " by UPI " + upiId;
    }
  }

  // Context: knows only the interface, never the concrete class
  static class Checkout {
    private PaymentStrategy strategy;

    Checkout(PaymentStrategy strategy) {
      this.strategy = strategy;
    }

    void setStrategy(PaymentStrategy strategy) {
      this.strategy = strategy;
    }

    void placeOrder(String orderId, double amount) {
      System.out.println(orderId + ": " + strategy.pay(amount));
    }
  }

  public static void main(String[] args) {
    Checkout checkout = new Checkout(new CardPayment("4242"));
    checkout.placeOrder("ORD-1", 1000);

    checkout.setStrategy(new UpiPayment("asha@bank")); // swap at runtime
    checkout.placeOrder("ORD-2", 1000);

    // one-method interface = functional interface, so a lambda works too
    checkout.setStrategy(amount -> "paid " + amount + " from wallet");
    checkout.placeOrder("ORD-3", 250);

    // a registry replaces "switch (type)": a new type is one new entry
    Map<String, PaymentStrategy> registry =
        Map.of("CARD", new CardPayment("1111"), "UPI", new UpiPayment("ravi@bank"));
    checkout.setStrategy(registry.get("UPI"));
    checkout.placeOrder("ORD-4", 500);
  }
}
