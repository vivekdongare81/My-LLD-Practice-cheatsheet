package com.lld.design_patterns.structural;

// DECORATOR - wrap an object to add behaviour, keeping the same interface
public class DecoratorDemo {

  interface Beverage {
    String description();

    double cost();
  }

  // Concrete components
  static class Espresso implements Beverage {
    public String description() { return "Espresso"; }
    public double cost() { return 100; }
  }

  static class GreenTea implements Beverage {
    public String description() { return "Green tea"; }
    public double cost() { return 80; }
  }

  // Base decorator: IS-A Beverage and HAS-A Beverage
  abstract static class AddOn implements Beverage {
    protected final Beverage inner;

    AddOn(Beverage inner) { this.inner = inner; }
  }

  static class Milk extends AddOn {
    Milk(Beverage inner) { super(inner); }
    public String description() { return inner.description() + " + milk"; }
    public double cost() { return inner.cost() + 20; }
  }

  static class Caramel extends AddOn {
    Caramel(Beverage inner) { super(inner); }
    public String description() { return inner.description() + " + caramel"; }
    public double cost() { return inner.cost() + 30; }
  }

  // A decorator can change the result, not just add to it
  static class FestivalOffer extends AddOn {
    FestivalOffer(Beverage inner) { super(inner); }
    public String description() { return inner.description() + " (10% off)"; }
    public double cost() { return inner.cost() * 0.9; }
  }

  static void print(Beverage b) {
    System.out.println(b.description() + " = " + b.cost());
  }

  public static void main(String[] args) {
    print(new Espresso());
    print(new Milk(new Espresso()));
    print(new Caramel(new Milk(new Milk(new Espresso()))));  // double milk: just wrap twice
    print(new FestivalOffer(new Caramel(new GreenTea())));   // discount on the whole drink
    print(new Caramel(new FestivalOffer(new GreenTea())));   // order matters
  }
}
