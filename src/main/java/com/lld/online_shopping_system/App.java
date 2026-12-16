package com.lld.online_shopping_system;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.online_shopping_system.discount.BuyXGetYDiscount;
import com.lld.online_shopping_system.discount.FlatDiscount;
import com.lld.online_shopping_system.discount.PercentageDiscount;
import com.lld.online_shopping_system.payment.UpiPayment;

public class App {
  public static void main(String[] args) throws InterruptedException {
    ShoppingService shop = ShoppingService.getInstance();
    shop.addObserver(order -> System.out.println("  [order tracking] " + order.getId() + " "
        + order.getStatus() + " for " + order.getUser().getName()));

    // ------- CATALOG + STOCK
    shop.addProduct(new Product("P1", "Wireless Mouse", Category.ELECTRONICS, 800), 50);
    shop.addProduct(new Product("P2", "Cotton Socks", Category.FASHION, 150), 100);
    shop.addProduct(new Product("P3", "Game Console", Category.ELECTRONICS, 30000), 3);
    for (int i = 1; i <= 5; i++) {
      shop.registerUser(new User("U" + i, "Buyer" + i));
    }

    // ------- SEARCH
    shop.searchProducts("electronics").forEach(p -> System.out.println("Found: " + p.getName() + " " + p.getPrice()));

    // ------- DISCOUNTS: buy 2 get 1 socks -> 10% off (max 500) -> coupon 200 off above 1500
    shop.addStoreDiscount(new BuyXGetYDiscount("P2", 2, 1));
    shop.addStoreDiscount(new PercentageDiscount(10, 500));
    shop.addCoupon("SAVE200", new FlatDiscount("Coupon SAVE200 (min 1500)", 200, 1500));

    // ------- CART WITH STACKED DISCOUNTS
    shop.addToCart("U1", "P1", 2);
    shop.addToCart("U1", "P2", 3);
    System.out.println("\nBill for Buyer1:\n" + shop.priceCart("U1", Optional.of("SAVE200")));
    Order order = shop.checkout("U1", new UpiPayment("buyer1@upi"), Optional.of("SAVE200"));

    // ------- ORDER STATUS: ship, then a late cancel is rejected
    shop.updateOrderStatus(order.getId(), OrderStatus.SHIPPED);
    try {
      shop.updateOrderStatus(order.getId(), OrderStatus.CANCELLED);
    } catch (IllegalStateException e) {
      System.out.println("Rejected: " + e.getMessage());
    }

    // ------- CONCURRENCY: 5 buyers race for the last 3 consoles
    System.out.println("\n--- 5 buyers, 3 consoles in stock");
    AtomicInteger bought = new AtomicInteger();
    List<Thread> threads = new ArrayList<>();
    for (int i = 1; i <= 5; i++) {
      String userId = "U" + i;
      shop.addToCart(userId, "P3", 1);
      threads.add(new Thread(() -> {
        try {
          shop.checkout(userId, new UpiPayment(userId + "@upi"), Optional.empty());
          bought.incrementAndGet();
        } catch (OutOfStockException e) {
          System.out.println("  " + userId + ": " + e.getMessage());
        }
      }));
    }
    threads.forEach(Thread::start);
    for (Thread t : threads) {
      t.join();
    }
    System.out.println("Consoles sold: " + bought.get() + " (expected 3), stock left: " + shop.getStock("P3"));
  }
}
