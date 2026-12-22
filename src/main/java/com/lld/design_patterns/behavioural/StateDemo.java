package com.lld.design_patterns.behavioural;

// State: what the machine does depends on its current state. Each state is a class that
// handles the actions and picks the next state, so there is no big switch on status.
public class StateDemo {

  interface State {
    void insertCoin(VendingMachine m, int amount);
    void select(VendingMachine m, int price);
  }

  static class IdleState implements State {
    @Override public void insertCoin(VendingMachine m, int amount) {
      m.balance += amount;
      System.out.println("  inserted " + amount + ", balance " + m.balance);
      m.setState(new HasMoneyState());
    }
    @Override public void select(VendingMachine m, int price) { System.out.println("  insert money first"); }
  }

  static class HasMoneyState implements State {
    @Override public void insertCoin(VendingMachine m, int amount) {
      m.balance += amount;
      System.out.println("  inserted " + amount + ", balance " + m.balance);
    }
    @Override public void select(VendingMachine m, int price) {
      if (m.balance < price) {
        System.out.println("  need " + (price - m.balance) + " more");
        return;
      }
      m.stock--;
      System.out.println("  dispensed, change " + (m.balance - price));
      m.balance = 0;
      m.setState(m.stock == 0 ? new SoldOutState() : new IdleState());
    }
  }

  static class SoldOutState implements State {
    @Override public void insertCoin(VendingMachine m, int amount) { System.out.println("  sold out, returned " + amount); }
    @Override public void select(VendingMachine m, int price) { System.out.println("  sold out"); }
  }

  // Context: holds the data and hands every action to the current state
  static class VendingMachine {
    private State state = new IdleState();
    private int balance;
    private int stock;

    VendingMachine(int stock) {
      this.stock = stock;
    }

    void setState(State next) {
      System.out.println("  state " + name(state) + " -> " + name(next));
      state = next;
    }

    private static String name(State s) {
      return s.getClass().getSimpleName();
    }

    void insertCoin(int amount) { state.insertCoin(this, amount); }
    void select(int price) { state.select(this, price); }
  }

  public static void main(String[] args) {
    VendingMachine machine = new VendingMachine(1); // one item left, price 30
    System.out.println("select with no money:");
    machine.select(30);
    System.out.println("insert 20, select:");
    machine.insertCoin(20);
    machine.select(30);
    System.out.println("insert 20 more, select:");
    machine.insertCoin(20);
    machine.select(30);
    System.out.println("insert 10 after the last item:");
    machine.insertCoin(10);
  }
}
