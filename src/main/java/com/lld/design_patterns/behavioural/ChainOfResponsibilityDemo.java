package com.lld.design_patterns.behavioural;

// Chain of responsibility: each handler checks one thing, then passes the request on or stops it.
public class ChainOfResponsibilityDemo {

  record Request(String user, String token, int itemCount) {}

  abstract static class Handler {
    private Handler next;

    Handler linkWith(Handler next) { // returns next, so links read left to right
      this.next = next;
      return next;
    }

    boolean handle(Request request) {
      if (!check(request)) {
        return false; // stop the chain here
      }
      return next == null || next.handle(request);
    }

    protected abstract boolean check(Request request);
  }

  static class AuthHandler extends Handler {
    @Override
    protected boolean check(Request r) {
      boolean ok = "valid-token".equals(r.token());
      System.out.println("  auth: " + (ok ? "ok" : "rejected, bad token"));
      return ok;
    }
  }

  static class RateLimitHandler extends Handler {
    private final int limit;
    private int used = 0;

    RateLimitHandler(int limit) {
      this.limit = limit;
    }

    @Override
    protected boolean check(Request r) {
      boolean ok = ++used <= limit;
      System.out.println("  rate limit: " + (ok ? "ok " + used + "/" + limit : "rejected, too many"));
      return ok;
    }
  }

  static class ValidationHandler extends Handler {
    @Override
    protected boolean check(Request r) {
      boolean ok = r.itemCount() > 0;
      System.out.println("  validation: " + (ok ? "ok" : "rejected, empty cart"));
      return ok;
    }
  }

  public static void main(String[] args) {
    Handler chain = new AuthHandler();
    chain.linkWith(new RateLimitHandler(2)).linkWith(new ValidationHandler());

    Request[] requests = {
      new Request("asha", "valid-token", 3),
      new Request("ravi", "bad-token", 1),
      new Request("asha", "valid-token", 0),
      new Request("asha", "valid-token", 2)
    };
    for (Request r : requests) {
      System.out.println(r.user() + " places an order:");
      System.out.println("  => " + (chain.handle(r) ? "ACCEPTED" : "REJECTED"));
    }
  }
}
