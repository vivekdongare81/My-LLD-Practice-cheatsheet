package com.lld.design_patterns.behavioural;

import java.util.List;

// Visitor: add new operations (tax, shipping) over a fixed set of item types
// without editing the item classes. Then the Java 21 way: sealed types + switch.
public class VisitorDemo {

  sealed interface Item permits Book, Food, Electronics {
    <R> R accept(ItemVisitor<R> visitor); // first dispatch: on the item's real type
  }

  record Book(String title, double price) implements Item {
    @Override public <R> R accept(ItemVisitor<R> v) { return v.visitBook(this); } // second dispatch
  }

  record Food(String name, double price, double kg) implements Item {
    @Override public <R> R accept(ItemVisitor<R> v) { return v.visitFood(this); }
  }

  record Electronics(String name, double price) implements Item {
    @Override public <R> R accept(ItemVisitor<R> v) { return v.visitElectronics(this); }
  }

  interface ItemVisitor<R> {
    R visitBook(Book b);
    R visitFood(Food f);
    R visitElectronics(Electronics e);
  }

  // each new operation is one new visitor class; the items never change
  static class TaxVisitor implements ItemVisitor<Double> {
    @Override public Double visitBook(Book b) { return 0.0; } // books are tax-free
    @Override public Double visitFood(Food f) { return f.price() * 0.05; }
    @Override public Double visitElectronics(Electronics e) { return e.price() * 0.18; }
  }

  static class ShippingVisitor implements ItemVisitor<Double> {
    @Override public Double visitBook(Book b) { return 40.0; }
    @Override public Double visitFood(Food f) { return f.kg() * 10; }
    @Override public Double visitElectronics(Electronics e) { return 100.0; } // insured
  }

  // Java 21: pattern matching on a sealed type. No accept(), and the compiler
  // fails the build if a new Item type is not handled here.
  static double tax(Item item) {
    return switch (item) {
      case Book b -> 0.0;
      case Food f -> f.price() * 0.05;
      case Electronics e -> e.price() * 0.18;
    };
  }

  public static void main(String[] args) {
    List<Item> cart = List.of(new Book("LLD", 500), new Food("Rice", 200, 5), new Electronics("Mouse", 1000));
    TaxVisitor taxVisitor = new TaxVisitor();
    ShippingVisitor shipping = new ShippingVisitor();
    for (Item item : cart) {
      System.out.println(item + " tax=" + item.accept(taxVisitor) + " shipping=" + item.accept(shipping)
          + " tax(switch)=" + tax(item));
    }
    double totalTax = cart.stream().mapToDouble(i -> i.accept(taxVisitor)).sum();
    System.out.println("total tax = " + totalTax);
  }
}
