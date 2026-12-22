package com.lld.design_patterns.structural;

// ADAPTER - make an existing class fit the interface your code expects
public class AdapterDemo {

  // Target: the interface our checkout code is written against
  interface PaymentProcessor {
    boolean pay(String orderId, double amountInRupees);
  }

  // Adaptee: a third-party client we cannot change (different names, units, return type)
  static class LegacyBankClient {
    int makeTransfer(String reference, long amountInPaise, String currency) {
      System.out.println("  bank: transfer " + amountInPaise + " paise " + currency + " ref=" + reference);
      return amountInPaise <= 500_000 ? 0 : 51;   // limit Rs 5,000; 0 = OK, 51 = no funds
    }
  }

  // ---- Object adapter: HOLDS the adaptee (composition). Preferred.
  static class BankObjectAdapter implements PaymentProcessor {
    private final LegacyBankClient bank;

    BankObjectAdapter(LegacyBankClient bank) { this.bank = bank; }

    public boolean pay(String orderId, double amountInRupees) {
      long paise = Math.round(amountInRupees * 100);   // convert units
      int code = bank.makeTransfer("ORD-" + orderId, paise, "INR");
      return code == 0;                                // convert result
    }
  }

  // ---- Class adapter: EXTENDS the adaptee (inheritance). Locked to one class.
  static class BankClassAdapter extends LegacyBankClient implements PaymentProcessor {
    public boolean pay(String orderId, double amountInRupees) {
      return makeTransfer("ORD-" + orderId, Math.round(amountInRupees * 100), "INR") == 0;
    }
  }

  // Client: knows only PaymentProcessor
  static class CheckoutService {
    private final PaymentProcessor processor;

    CheckoutService(PaymentProcessor processor) { this.processor = processor; }

    void checkout(String orderId, double amount) {
      System.out.println("order " + orderId + " paid? " + processor.pay(orderId, amount));
    }
  }

  public static void main(String[] args) {
    CheckoutService viaObject = new CheckoutService(new BankObjectAdapter(new LegacyBankClient()));
    viaObject.checkout("A1", 499.99);
    viaObject.checkout("A2", 7500);
    CheckoutService viaClass = new CheckoutService(new BankClassAdapter());
    viaClass.checkout("A3", 120);
  }
}
