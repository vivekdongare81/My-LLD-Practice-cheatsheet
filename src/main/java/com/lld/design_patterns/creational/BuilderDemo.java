package com.lld.design_patterns.creational;

import java.util.ArrayList;
import java.util.List;

// BUILDER - build an object with many optional parts step by step, then freeze it
public class BuilderDemo {

  enum Size { SMALL, MEDIUM, LARGE }

  // The problem: telescoping constructors. Which number is which?
  static class CoffeeTelescoping {
    CoffeeTelescoping(Size size) { this(size, "none"); }
    CoffeeTelescoping(Size size, String milk) { this(size, milk, 0); }
    CoffeeTelescoping(Size size, String milk, int sugar) { this(size, milk, sugar, 0); }
    CoffeeTelescoping(Size size, String milk, int sugar, int shots) {
      System.out.println("telescoping: " + size + ", " + milk + ", " + sugar + ", " + shots);
    }
  }

  // The fix: an immutable product with a static nested Builder
  static final class Coffee {
    private final Size size;              // required
    private final String milk;            // optional from here on
    private final int sugar;
    private final int extraShots;
    private final List<String> toppings;

    private Coffee(Builder b) {
      this.size = b.size;
      this.milk = b.milk;
      this.sugar = b.sugar;
      this.extraShots = b.extraShots;
      this.toppings = List.copyOf(b.toppings);  // unmodifiable copy
    }

    static Builder builder(Size size) { return new Builder(size); }  // required args up front

    @Override
    public String toString() {
      return size + " coffee, milk=" + milk + ", sugar=" + sugar
          + ", shots=" + extraShots + ", toppings=" + toppings;
    }

    static final class Builder {
      private final Size size;
      private String milk = "none";       // defaults live here
      private int sugar;
      private int extraShots;
      private final List<String> toppings = new ArrayList<>();

      private Builder(Size size) { this.size = size; }
      Builder milk(String milk) { this.milk = milk; return this; }
      Builder sugar(int spoons) { this.sugar = spoons; return this; }
      Builder extraShots(int shots) { this.extraShots = shots; return this; }
      Builder topping(String t) { toppings.add(t); return this; }

      Coffee build() {                    // cross-field checks in one place
        if (extraShots > 3) throw new IllegalStateException("max 3 extra shots");
        if (size == Size.SMALL && extraShots > 1) throw new IllegalStateException("small cup fits 1 extra shot");
        return new Coffee(this);
      }
    }
  }

  // Modern option for small value objects: a record (immutable, validated, no builder)
  record Receipt(String orderId, double amount) {
    Receipt {
      if (amount < 0) throw new IllegalArgumentException("negative amount");
    }
  }

  public static void main(String[] args) {
    new CoffeeTelescoping(Size.LARGE, "oat", 0, 2);        // what is 0? what is 2?
    Coffee latte = Coffee.builder(Size.LARGE).milk("oat").extraShots(2).topping("cinnamon").build();
    System.out.println("builder:     " + latte);
    try {
      Coffee.builder(Size.SMALL).extraShots(2).build();
    } catch (IllegalStateException e) {
      System.out.println("build() rejected: " + e.getMessage());
    }
    System.out.println("record:      " + new Receipt("O-9", 250.0));
  }
}
