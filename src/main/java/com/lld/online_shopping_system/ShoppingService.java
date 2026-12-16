package com.lld.online_shopping_system;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import com.lld.online_shopping_system.discount.Discount;
import com.lld.online_shopping_system.payment.PaymentStrategy;

// Double Lock SINGLETON
public class ShoppingService {
  private static volatile ShoppingService instance;
  private final Map<String, User> users = new ConcurrentHashMap<>();
  private final Map<String, Product> products = new ConcurrentHashMap<>();
  private final Map<String, Order> orders = new ConcurrentHashMap<>();
  private final Map<String, Discount> coupons = new ConcurrentHashMap<>();
  private final List<Discount> storeDiscounts = new CopyOnWriteArrayList<>();
  private final List<OrderObserver> observers = new CopyOnWriteArrayList<>();
  private final Inventory inventory = new Inventory();
  private final AtomicInteger orderCounter = new AtomicInteger();

  private ShoppingService() {
  }

  public static ShoppingService getInstance() {
    if (instance == null) {
      synchronized (ShoppingService.class) {
        if (instance == null) {
          instance = new ShoppingService();
        }
      }
    }
    return instance;
  }

  public void registerUser(User user) {
    users.put(user.getId(), user);
  }

  public void addProduct(Product product, int stock) {
    products.put(product.getId(), product);
    inventory.addStock(product.getId(), stock);
  }

  public List<Product> searchProducts(String keyword) {
    String key = keyword.toLowerCase();
    return products.values().stream()
        .filter(p -> p.getName().toLowerCase().contains(key) || p.getCategory().name().equalsIgnoreCase(key))
        .sorted(Comparator.comparing(Product::getPrice))
        .toList();
  }

  public void addToCart(String userId, String productId, int quantity) {
    find(users, userId, "user").getCart().add(find(products, productId, "product"), quantity);
  }

  public void addStoreDiscount(Discount discount) {
    storeDiscounts.add(discount);
  }

  public void addCoupon(String code, Discount discount) {
    coupons.put(code, discount);
  }

  public Bill priceCart(String userId, Optional<String> couponCode) {
    return price(find(users, userId, "user").getCart().getItems(), couponCode);
  }

  public Order checkout(String userId, PaymentStrategy payment, Optional<String> couponCode) {
    User user = find(users, userId, "user");
    List<OrderItem> items = user.getCart().getItems();
    if (items.isEmpty()) {
      throw new IllegalStateException("Cart is empty for " + user.getName());
    }
    Bill bill = price(items, couponCode);

    // reserve every line or none
    List<OrderItem> reserved = new ArrayList<>();
    for (OrderItem item : items) {
      if (!inventory.reserve(item.getProduct().getId(), item.getQuantity())) {
        reserved.forEach(this::releaseStock);
        throw new OutOfStockException(item.getProduct().getName() + " is out of stock");
      }
      reserved.add(item);
    }
    Order order = new Order("ORD-" + orderCounter.incrementAndGet(), user, items, bill.getTotal());
    if (!payment.pay(order.getId(), order.getTotalPrice())) {
      items.forEach(this::releaseStock);
      order.moveTo(OrderStatus.CANCELLED);
      throw new IllegalStateException("Payment failed for " + order.getId());
    }
    order.moveTo(OrderStatus.PLACED);
    orders.put(order.getId(), order);
    user.getCart().clear();
    notifyObservers(order);
    return order;
  }

  public void updateOrderStatus(String orderId, OrderStatus next) {
    Order order = find(orders, orderId, "order");
    order.moveTo(next); // rejects illegal moves, e.g. cancel after SHIPPED
    if (next == OrderStatus.CANCELLED) {
      order.getItems().forEach(this::releaseStock);
    }
    notifyObservers(order);
  }

  // stacking rule: sort by stage, each discount works on what the previous left
  private Bill price(List<OrderItem> items, Optional<String> couponCode) {
    List<Discount> discounts = new ArrayList<>(storeDiscounts);
    couponCode.map(code -> find(coupons, code, "coupon")).ifPresent(discounts::add);
    discounts.sort(Comparator.comparingInt(Discount::getStage));
    Bill bill = new Bill(items);
    for (Discount discount : discounts) {
      bill.applyDiscount(discount.getName(), discount.amountOff(items, bill.getTotal()));
    }
    return bill;
  }

  private void releaseStock(OrderItem item) {
    inventory.release(item.getProduct().getId(), item.getQuantity());
  }

  public void addObserver(OrderObserver observer) {
    observers.add(observer);
  }

  private void notifyObservers(Order order) {
    observers.forEach(o -> o.onOrderUpdate(order));
  }

  public int getStock(String productId) {
    return inventory.getStock(productId);
  }

  private static <T> T find(Map<String, T> map, String id, String what) {
    T value = map.get(id);
    if (value == null) {
      throw new IllegalArgumentException("Unknown " + what + " " + id);
    }
    return value;
  }
}
