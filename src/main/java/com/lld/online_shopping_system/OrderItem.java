package com.lld.online_shopping_system;

// one line of a cart or an order
public class OrderItem {
  private final Product product;
  private final int quantity;

  public OrderItem(Product product, int quantity) {
    if (quantity <= 0) {
      throw new IllegalArgumentException("Quantity must be positive");
    }
    this.product = product;
    this.quantity = quantity;
  }

  public double getTotal() {
    return product.getPrice() * quantity;
  }

  public Product getProduct() {
    return product;
  }

  public int getQuantity() {
    return quantity;
  }
}
