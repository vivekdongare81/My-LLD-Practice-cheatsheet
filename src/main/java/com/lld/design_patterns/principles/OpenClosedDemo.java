package com.lld.design_patterns.principles;

import java.util.List;

// OCP - open for extension, closed for modification
public class OpenClosedDemo {

  // ---- VIOLATION: every new customer type means editing this switch
  static class BadDiscountCalculator {
    double discount(String customerType, double amount) {
      switch (customerType) {
        case "REGULAR":
          return 0;
        case "PREMIUM":
          return amount * 0.10;
        default:
          throw new IllegalArgumentException("unknown type " + customerType);
      }
    }
  }

  // ---- FIX: depend on an abstraction; add a new class for a new rule
  interface DiscountRule {
    double discount(double amount);
  }

  static class NoDiscount implements DiscountRule {
    public double discount(double amount) {
      return 0;
    }
  }

  static class PremiumDiscount implements DiscountRule {
    public double discount(double amount) {
      return amount * 0.10;
    }
  }

  // Added later. DiscountCalculator below was NOT edited.
  static class FestivalDiscount implements DiscountRule {
    public double discount(double amount) {
      return Math.min(amount * 0.25, 200);
    }
  }

  static class DiscountCalculator {
    double finalPrice(double amount, DiscountRule rule) {
      return amount - rule.discount(amount);
    }
  }

  public static void main(String[] args) {
    BadDiscountCalculator bad = new BadDiscountCalculator();
    System.out.println("[bad]  PREMIUM -> " + bad.discount("PREMIUM", 1000));
    try {
      bad.discount("FESTIVAL", 1000);
    } catch (IllegalArgumentException e) {
      System.out.println("[bad]  " + e.getMessage() + " -> must edit the switch");
    }

    DiscountCalculator calc = new DiscountCalculator();
    for (DiscountRule rule : List.of(new NoDiscount(), new PremiumDiscount(), new FestivalDiscount())) {
      System.out.println("[good] " + rule.getClass().getSimpleName() + " -> " + calc.finalPrice(1000, rule));
    }
  }
}
