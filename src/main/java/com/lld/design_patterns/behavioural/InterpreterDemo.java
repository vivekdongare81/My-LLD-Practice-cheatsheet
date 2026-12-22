package com.lld.design_patterns.behavioural;

import java.util.List;

// Interpreter: a tiny rule language built as a tree of expression objects.
// Rule: free shipping if amount > 1000 AND (member OR first order).
public class InterpreterDemo {

  record Order(double amount, boolean member, boolean firstOrder) {}

  interface Expr {
    boolean eval(Order order);
  }

  // terminal expressions: read one fact from the context
  record AmountAbove(double limit) implements Expr {
    @Override public boolean eval(Order o) { return o.amount() > limit; }
    @Override public String toString() { return "amount > " + limit; }
  }

  record IsMember() implements Expr {
    @Override public boolean eval(Order o) { return o.member(); }
    @Override public String toString() { return "member"; }
  }

  record IsFirstOrder() implements Expr {
    @Override public boolean eval(Order o) { return o.firstOrder(); }
    @Override public String toString() { return "firstOrder"; }
  }

  // non-terminal expressions: combine other expressions
  record And(Expr left, Expr right) implements Expr {
    @Override public boolean eval(Order o) { return left.eval(o) && right.eval(o); }
    @Override public String toString() { return "(" + left + " AND " + right + ")"; }
  }

  record Or(Expr left, Expr right) implements Expr {
    @Override public boolean eval(Order o) { return left.eval(o) || right.eval(o); }
    @Override public String toString() { return "(" + left + " OR " + right + ")"; }
  }

  public static void main(String[] args) {
    Expr freeShipping = new And(new AmountAbove(1000), new Or(new IsMember(), new IsFirstOrder()));
    System.out.println("rule: " + freeShipping);
    List<Order> orders = List.of(
        new Order(1500, true, false), new Order(1500, false, false), new Order(500, true, true));
    for (Order o : orders) {
      System.out.println(o + " -> free shipping: " + freeShipping.eval(o));
    }
  }
}
