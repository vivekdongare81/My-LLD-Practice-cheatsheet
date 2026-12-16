package com.lld.key_value_store;

public class StoreClosedException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  public StoreClosedException() {
    super("Store is closed");
  }
}
