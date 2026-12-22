package com.lld.design_patterns.principles;

// ISP - no client should be forced to depend on methods it does not use
public class InterfaceSegregationDemo {

  // ---- VIOLATION: one fat interface
  interface Machine {
    void print(String doc);

    void scan(String doc);

    void fax(String doc);
  }

  // A basic printer is forced to "implement" scan and fax by throwing.
  static class BasicPrinterBad implements Machine {
    public void print(String doc) {
      System.out.println("[bad]  printing " + doc);
    }

    public void scan(String doc) {
      throw new UnsupportedOperationException("scan not supported");
    }

    public void fax(String doc) {
      throw new UnsupportedOperationException("fax not supported");
    }
  }

  // ---- FIX: small role interfaces; a class picks only what it can do
  interface Printer {
    void print(String doc);
  }

  interface DocScanner {
    void scan(String doc);
  }

  static class BasicPrinter implements Printer {
    public void print(String doc) {
      System.out.println("[good] printing " + doc);
    }
  }

  static class OfficeMachine implements Printer, DocScanner {
    public void print(String doc) {
      System.out.println("[good] office printing " + doc);
    }

    public void scan(String doc) {
      System.out.println("[good] office scanning " + doc);
    }
  }

  public static void main(String[] args) {
    Machine bad = new BasicPrinterBad();
    bad.print("invoice.pdf");
    try {
      bad.scan("invoice.pdf"); // compiles fine, fails at runtime
    } catch (UnsupportedOperationException e) {
      System.out.println("[bad]  runtime error: " + e.getMessage());
    }

    Printer p = new BasicPrinter();
    p.print("invoice.pdf");
    OfficeMachine office = new OfficeMachine();
    office.print("contract.pdf");
    office.scan("contract.pdf");
    // new BasicPrinter().scan(...) does not compile: the mistake is caught early
  }
}
