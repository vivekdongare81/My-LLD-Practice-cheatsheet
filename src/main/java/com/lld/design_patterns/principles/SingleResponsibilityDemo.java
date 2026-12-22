package com.lld.design_patterns.principles;

import java.util.ArrayList;
import java.util.List;

// SRP - a class should have only one reason to change
public class SingleResponsibilityDemo {

  record Item(String name, double price, int qty) {}

  // ---- VIOLATION: one class calculates, formats and saves.
  // A tax change, a receipt layout change and a DB change all edit this class.
  static class BadInvoiceService {
    void checkout(List<Item> items) {
      double total = 0;
      for (Item i : items) {
        total += i.price() * i.qty();
      }
      total = total * 1.18; // tax rule hard-coded here
      String receipt = "TOTAL=" + total; // formatting here
      System.out.println("[bad]  INSERT INTO invoices VALUES('" + receipt + "')"); // SQL here
    }
  }

  // ---- FIX: one job per class
  static class TaxCalculator {
    double total(List<Item> items) {
      double sum = items.stream().mapToDouble(i -> i.price() * i.qty()).sum();
      return sum * 1.18;
    }
  }

  static class ReceiptFormatter {
    String format(double total) {
      return String.format("Total: %.2f", total);
    }
  }

  static class InvoiceRepository {
    private final List<String> rows = new ArrayList<>();

    void save(String receipt) {
      rows.add(receipt);
      System.out.println("[good] saved -> " + receipt + " (rows=" + rows.size() + ")");
    }
  }

  // Only coordinates the three helpers; it has no business rules of its own.
  static class InvoiceService {
    private final TaxCalculator calculator = new TaxCalculator();
    private final ReceiptFormatter formatter = new ReceiptFormatter();
    private final InvoiceRepository repository = new InvoiceRepository();

    void checkout(List<Item> items) {
      repository.save(formatter.format(calculator.total(items)));
    }
  }

  public static void main(String[] args) {
    List<Item> cart = List.of(new Item("pen", 10, 2), new Item("book", 100, 1));
    new BadInvoiceService().checkout(cart);
    new InvoiceService().checkout(cart);
  }
}
