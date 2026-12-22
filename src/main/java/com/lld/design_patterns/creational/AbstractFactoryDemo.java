package com.lld.design_patterns.creational;

// ABSTRACT FACTORY - create a family of related objects that must match each other
public class AbstractFactoryDemo {

  // Product types
  interface PaymentMethod { String pay(double amount); }
  interface TaxPolicy { double tax(double amount); }
  interface InvoiceFormat { String render(double amount, double tax); }

  // The abstract factory: one create method per product in the family
  interface CheckoutKit {
    PaymentMethod payment();
    TaxPolicy taxPolicy();
    InvoiceFormat invoice();
  }

  // Family 1: India
  static class IndiaKit implements CheckoutKit {
    public PaymentMethod payment() { return amt -> String.format("UPI paid Rs %.2f", amt); }
    public TaxPolicy taxPolicy() { return amt -> amt * 0.18; }                 // GST
    public InvoiceFormat invoice() {
      return (amt, tax) -> String.format("GST invoice: %.2f + GST %.2f", amt, tax);
    }
  }

  // Family 2: US
  static class UsKit implements CheckoutKit {
    public PaymentMethod payment() { return amt -> String.format("Card charged $%.2f", amt); }
    public TaxPolicy taxPolicy() { return amt -> amt * 0.07; }                 // sales tax
    public InvoiceFormat invoice() {
      return (amt, tax) -> String.format("Sales invoice: %.2f + tax %.2f", amt, tax);
    }
  }

  // Client: knows only interfaces, so it can never mix UPI with US sales tax
  static class CheckoutService {
    private final CheckoutKit kit;

    CheckoutService(CheckoutKit kit) { this.kit = kit; }

    void checkout(double amount) {
      double tax = kit.taxPolicy().tax(amount);
      System.out.println("  " + kit.payment().pay(amount + tax));
      System.out.println("  " + kit.invoice().render(amount, tax));
    }
  }

  // The concrete family is chosen once, at startup
  static CheckoutKit kitFor(String country) {
    return switch (country) {
      case "IN" -> new IndiaKit();
      case "US" -> new UsKit();
      default -> throw new IllegalArgumentException("no kit for " + country);
    };
  }

  public static void main(String[] args) {
    for (String country : new String[] {"IN", "US"}) {
      System.out.println(country + ":");
      new CheckoutService(kitFor(country)).checkout(1000);
    }
  }
}
