package com.lld.design_patterns.creational;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.lang.reflect.Constructor;
import java.util.concurrent.Callable;

// SINGLETON - three ways to break one (reflection, serialization, cloning) and the fixes
public class SingletonBreakDemo {

  // No protection
  static class Config implements Serializable, Cloneable {
    private static final long serialVersionUID = 1L;
    static final Config INSTANCE = new Config();
    private Config() {}
    @Override
    protected Object clone() throws CloneNotSupportedException {
      return super.clone();                               // makes a field-by-field copy
    }
  }

  // Guarded against all three
  static class SafeConfig implements Serializable, Cloneable {
    private static final long serialVersionUID = 1L;
    static final SafeConfig INSTANCE = new SafeConfig();
    private SafeConfig() {
      if (INSTANCE != null) {                             // reflection fix
        throw new IllegalStateException("use SafeConfig.INSTANCE");
      }
    }
    private Object readResolve() { return INSTANCE; }    // serialization fix
    @Override
    protected Object clone() throws CloneNotSupportedException {
      throw new CloneNotSupportedException("singleton");  // cloning fix
    }
  }

  enum EnumConfig { INSTANCE }                            // safe by design

  static Object viaReflection(Class<?> type, Object... args) throws Exception {
    Constructor<?> c = type.getDeclaredConstructors()[0];
    c.setAccessible(true);
    return c.newInstance(args);
  }

  static Object viaSerialization(Object o) throws Exception {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
      out.writeObject(o);
    }
    try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
      return in.readObject();
    }
  }

  static void check(String label, Object original, Callable<Object> attack) {
    try {
      System.out.println(label + " -> same object? " + (attack.call() == original));
    } catch (Exception e) {
      Throwable root = e.getCause() != null ? e.getCause() : e;
      System.out.println(label + " -> blocked: " + root.getMessage());
    }
  }

  public static void main(String[] args) {
    check("reflection    Config    ", Config.INSTANCE, () -> viaReflection(Config.class));
    check("reflection    SafeConfig", SafeConfig.INSTANCE, () -> viaReflection(SafeConfig.class));
    check("reflection    enum      ", EnumConfig.INSTANCE, () -> viaReflection(EnumConfig.class, "X", 1));
    check("serialization Config    ", Config.INSTANCE, () -> viaSerialization(Config.INSTANCE));
    check("serialization SafeConfig", SafeConfig.INSTANCE, () -> viaSerialization(SafeConfig.INSTANCE));
    check("serialization enum      ", EnumConfig.INSTANCE, () -> viaSerialization(EnumConfig.INSTANCE));
    check("clone         Config    ", Config.INSTANCE, () -> Config.INSTANCE.clone());
    check("clone         SafeConfig", SafeConfig.INSTANCE, () -> SafeConfig.INSTANCE.clone());
  }
}
