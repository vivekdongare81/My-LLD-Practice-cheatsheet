package com.lld.design_patterns.behavioural;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

// Memento: save an object's state as a snapshot and restore it later, without
// showing the object's insides to whoever keeps the snapshot.
public class MementoDemo {

  interface Memento {} // opaque: the caretaker can hold it but can't read it

  // Originator: the object whose state is saved
  static class Cart {
    private final List<String> items = new ArrayList<>();
    private String coupon = "none";

    private record State(List<String> items, String coupon) implements Memento {}

    void add(String item) { items.add(item); }
    void applyCoupon(String code) { coupon = code; }

    Memento save() {
      return new State(List.copyOf(items), coupon); // copy the list: a deep enough snapshot
    }

    Memento saveShallow() {
      return new State(items, coupon); // BUG on purpose: shares the live list
    }

    void restore(Memento memento) {
      State s = (State) memento; // only Cart knows the real type
      items.clear();
      items.addAll(s.items());
      coupon = s.coupon();
    }

    @Override public String toString() { return items + " coupon=" + coupon; }
  }

  // Caretaker: stores snapshots, never looks inside them
  static class History {
    private final Deque<Memento> stack = new ArrayDeque<>();

    void push(Memento m) { stack.push(m); }
    Memento pop() { return stack.pop(); }
  }

  public static void main(String[] args) {
    Cart cart = new Cart();
    History history = new History();
    cart.add("book");
    history.push(cart.save()); // checkpoint 1
    cart.add("phone");
    cart.applyCoupon("SAVE10");
    history.push(cart.save()); // checkpoint 2
    cart.add("laptop");
    System.out.println("now:       " + cart);
    cart.restore(history.pop());
    System.out.println("restore 2: " + cart);
    cart.restore(history.pop());
    System.out.println("restore 1: " + cart);

    Memento shallow = cart.saveShallow();
    cart.add("pen"); // this edit leaks into the shallow snapshot
    // restore() clears the live list, which IS the snapshot's list, so both empty
    cart.restore(shallow);
    System.out.println("shallow restore lost everything: " + cart);
  }
}
